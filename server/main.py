import base64
import json
import os
import re
import subprocess
import tempfile
from pathlib import Path
from typing import Optional

from fastapi import FastAPI, HTTPException, Query
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import FileResponse
from pydantic import BaseModel
from starlette.background import BackgroundTask

app = FastAPI(title="PVLM AV DOWNLOADER API", version="2.1.0")

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["*"],
    allow_headers=["*"],
)

# Optional cookies file from Render env var (base64-encoded Netscape cookies.txt)
COOKIES_PATH = "/tmp/pvlm_cookies.txt"
if os.environ.get("YOUTUBE_COOKIES_B64"):
    try:
        Path(COOKIES_PATH).write_bytes(base64.b64decode(os.environ["YOUTUBE_COOKIES_B64"]))
    except Exception:
        pass


class InfoRequest(BaseModel):
    url: str
    playlist: bool = False


def is_playlist_url(url: str) -> bool:
    u = url.lower()
    return "/playlist" in u or ("list=" in u and "list=rd" not in u)


def safe_filename(name: str) -> str:
    return re.sub(r'[\\/:*?"<>|]+', "-", name).strip() or "pvlm-download"


def base_ytdlp_args() -> list[str]:
    args = [
        "yt-dlp",
        "--no-warnings",
        "--js-runtimes",
        "node",
        "--extractor-args",
        "youtube:player_client=android_vr,tv_embedded,ios,web",
    ]
    if Path(COOKIES_PATH).exists():
        args += ["--cookies", COOKIES_PATH]
    return args


@app.get("/")
@app.get("/health")
def health():
    return {"ok": True, "service": "PVLM AV DOWNLOADER API"}


@app.post("/api/info")
def get_info(req: InfoRequest):
    url = req.url.strip()
    if not url.startswith(("http://", "https://")):
        raise HTTPException(status_code=400, detail="Invalid URL")

    want_playlist = req.playlist or is_playlist_url(url)
    cmd = base_ytdlp_args() + ["--dump-single-json"]
    if want_playlist:
        cmd += ["--yes-playlist", "--flat-playlist"]
    else:
        cmd += ["--no-playlist"]
    cmd.append(url)

    proc = subprocess.run(cmd, capture_output=True, text=True, timeout=60)
    if proc.returncode != 0 or not proc.stdout.strip():
        lines = [l for l in (proc.stderr or "").splitlines() if l.strip()]
        raise HTTPException(
            status_code=400,
            detail=(lines[-1] if lines else "Failed to extract media info"),
        )

    data = json.loads(proc.stdout)
    if data.get("_type") == "playlist" and data.get("entries"):
        entries = []
        for idx, e in enumerate(data.get("entries", []), start=1):
            if not e:
                continue
            vid_url = e.get("url") or e.get("webpage_url") or ""
            if vid_url and not vid_url.startswith("http") and e.get("id"):
                vid_url = f"https://www.youtube.com/watch?v={e['id']}"
            entries.append(
                {
                    "index": idx,
                    "id": e.get("id", str(idx)),
                    "title": e.get("title") or f"Item #{idx}",
                    "duration": e.get("duration"),
                    "uploader": e.get("uploader") or e.get("channel") or "",
                    "url": vid_url,
                }
            )
        return {
            "type": "playlist",
            "title": data.get("title") or "Playlist",
            "count": len(entries),
            "entries": entries,
        }

    formats = []
    for f in data.get("formats", []):
        fid = f.get("format_id")
        if not fid:
            continue
        vcodec = f.get("vcodec") or "none"
        acodec = f.get("acodec") or "none"
        if vcodec == "none" and acodec == "none":
            continue
        formats.append(
            {
                "id": fid,
                "ext": f.get("ext", ""),
                "height": f.get("height"),
                "abr": f.get("abr"),
                "filesize": f.get("filesize") or f.get("filesize_approx"),
                "isAudioOnly": vcodec == "none",
                "note": f.get("format_note") or "",
            }
        )

    return {
        "type": "video",
        "title": data.get("title") or "Media",
        "uploader": data.get("uploader") or data.get("channel") or "",
        "duration": data.get("duration"),
        "thumbnail": data.get("thumbnail") or "",
        "url": data.get("webpage_url") or url,
        "formats": formats[-24:],
    }


@app.get("/api/download")
def download_media(
    url: str = Query(...),
    mode: str = Query("video"),
    quality: str = Query("best"),
    format_id: Optional[str] = Query(None),
):
    if not url.startswith(("http://", "https://")):
        raise HTTPException(status_code=400, detail="Invalid URL")

    tmp_dir = tempfile.mkdtemp(prefix="pvlm_")
    out_tpl = os.path.join(tmp_dir, "%(title).120s.%(ext)s")

    def build_cmd(fallback: bool = False):
        cmd = base_ytdlp_args() + ["--no-playlist", "-o", out_tpl]
        if fallback:
            cmd += ["-f", "bestaudio/best" if mode == "audio" else "best"]
        elif format_id:
            cmd += ["-f", format_id]
        elif mode == "audio":
            q_map = {"high": "0", "medium": "5", "low": "8"}
            cmd += ["-x", "--audio-format", "mp3", "--audio-quality", q_map.get(quality, "0")]
        else:
            res_map = {
                "1080": "bestvideo[height<=1080][ext=mp4]+bestaudio[ext=m4a]/best[height<=1080]/best",
                "720": "bestvideo[height<=720][ext=mp4]+bestaudio[ext=m4a]/best[height<=720]/best",
                "480": "bestvideo[height<=480][ext=mp4]+bestaudio[ext=m4a]/best[height<=480]/best",
            }
            fmt = res_map.get(quality, "bestvideo[ext=mp4]+bestaudio[ext=m4a]/best[ext=mp4]/best")
            cmd += ["-f", fmt, "--merge-output-format", "mp4"]
        cmd.append(url)
        return cmd

    def cleanup():
        for p in Path(tmp_dir).glob("*"):
            try:
                p.unlink()
            except Exception:
                pass
        try:
            Path(tmp_dir).rmdir()
        except Exception:
            pass

    proc = subprocess.run(build_cmd(False), capture_output=True, text=True, timeout=240)
    if proc.returncode != 0:
        proc = subprocess.run(build_cmd(False), capture_output=True, text=True, timeout=240)
    if proc.returncode != 0:
        proc = subprocess.run(build_cmd(True), capture_output=True, text=True, timeout=240)

    files = [p for p in Path(tmp_dir).glob("*") if p.is_file() and not p.name.endswith(".part")]
    if proc.returncode != 0 or not files:
        lines = [l for l in (proc.stderr or "").splitlines() if l.strip()]
        cleanup()
        raise HTTPException(status_code=500, detail=(lines[-1] if lines else "Download failed"))

    target = files[0]
    return FileResponse(
        path=str(target),
        filename=safe_filename(target.name),
        media_type="application/octet-stream",
        background=BackgroundTask(cleanup),
    )
