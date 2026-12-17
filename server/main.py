import base64
import json
import mimetypes
import os
import re
import shutil
import socket
import subprocess
import tempfile
import time
import uuid
from pathlib import Path
from typing import Optional

from fastapi import FastAPI, HTTPException, Query
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import FileResponse
from pydantic import BaseModel
from starlette.background import BackgroundTask

app = FastAPI(title="AV DOWNLOADER API", version="2.2.0")

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["*"],
    allow_headers=["*"],
    expose_headers=["Content-Disposition"],
)

# Optional cookies file & residential proxy from Render env vars
COOKIES_PATH = "/tmp/pvlm_cookies.txt"
PROXY_URL = (os.environ.get("PROXY_URL") or "").strip()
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


def normalize_single_url(url: str) -> str:
    m = re.search(r"[?&]list=RD([A-Za-z0-9_-]{11})", url)
    if m:
        return f"https://youtu.be/{m.group(1)}"
    return url


def safe_filename(name: str) -> str:
    return re.sub(r'[\\/:*?"<>|]+', "-", name).strip() or "pvlm-download"


def find_ffmpeg() -> Optional[str]:
    p = shutil.which("ffmpeg")
    if p:
        return p
    try:
        import imageio_ffmpeg
        return imageio_ffmpeg.get_ffmpeg_exe()
    except Exception:
        return None


def is_warp_running() -> bool:
    try:
        with socket.create_connection(("127.0.0.1", 8086), timeout=0.4):
            return True
    except OSError:
        return False


def get_effective_proxy() -> str:
    if PROXY_URL:
        return PROXY_URL
    if is_warp_running():
        return "socks5://127.0.0.1:8086"
    return ""


def base_ytdlp_args(extra_client: Optional[str] = None, use_cookies: bool = True) -> list[str]:
    args = [
        "yt-dlp",
        "--force-ipv4",
        "--no-warnings",
        "--no-check-certificates",
        "--socket-timeout",
        "12",
        "--retries",
        "1",
    ]
    proxy = get_effective_proxy()
    if proxy:
        args += ["--proxy", proxy]
    ff = find_ffmpeg()
    if ff:
        args += ["--ffmpeg-location", ff]
    if extra_client:
        args += ["--extractor-args", f"youtube:player_client={extra_client}"]
    if use_cookies and Path(COOKIES_PATH).exists():
        args += ["--cookies", COOKIES_PATH]
    return args


@app.get("/")
@app.get("/health")
def health():
    warp_up = is_warp_running()
    warp_log = ""
    if not warp_up and Path("/tmp/warp.log").exists():
        try:
            warp_log = " | ".join(Path("/tmp/warp.log").read_text(errors="replace").splitlines()[-5:])
        except Exception:
            pass
    return {
        "ok": True,
        "service": "AV DOWNLOADER API",
        "cookies_loaded": Path(COOKIES_PATH).exists(),
        "proxy_loaded": bool(PROXY_URL) or warp_up,
        "warp_active": warp_up,
        "warp_log": warp_log,
    }


@app.post("/api/info")
def get_info(req: InfoRequest):
    url = req.url.strip()
    if not url.startswith(("http://", "https://")):
        raise HTTPException(status_code=400, detail="Invalid URL")

    want_playlist = req.playlist or is_playlist_url(url)
    target_url = url if want_playlist else normalize_single_url(url)
    extra_flags = ["--yes-playlist", "--flat-playlist"] if want_playlist else ["--no-playlist"]

    has_cookies = Path(COOKIES_PATH).exists()
    strategies = (
        [
            ("ios", False),
            ("web", True),
        ]
        if has_cookies
        else [
            ("ios", False),
            ("mweb", False),
        ]
    )
    proc = None
    last_err = ""
    for client, use_cookies in strategies:
        cmd = base_ytdlp_args(client, use_cookies) + ["--dump-single-json"] + extra_flags + [target_url]
        try:
            proc = subprocess.run(
                cmd, capture_output=True, text=True, encoding="utf-8", errors="replace", timeout=22
            )
            if proc.returncode == 0 and proc.stdout.strip():
                break
            lines = [l for l in (proc.stderr or "").splitlines() if l.strip()]
            if lines:
                last_err = f"[{client}] {lines[-1]}"
        except subprocess.TimeoutExpired:
            last_err = f"[{client}] timed out after 22s"
            proc = None
            continue

    if not proc or proc.returncode != 0 or not proc.stdout.strip():
        raise HTTPException(status_code=400, detail=last_err or "Failed to extract media info")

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


# Short-lived prepared download registry: token -> (tmp_dir, file_path, clean_name, created_at)
PREPARED_FILES: dict[str, tuple[str, str, str, float]] = {}
PREPARED_TTL_SECONDS = 1800  # Keep 30 min so Queue playback works


def prune_expired_prepared():
    now = time.time()
    expired = [k for k, v in list(PREPARED_FILES.items()) if now - v[3] > PREPARED_TTL_SECONDS]
    for k in expired:
        entry = PREPARED_FILES.pop(k, None)
        if not entry:
            continue
        tmp_dir = entry[0]
        for p in Path(tmp_dir).glob("*"):
            try:
                p.unlink()
            except Exception:
                pass
        try:
            Path(tmp_dir).rmdir()
        except Exception:
            pass


class PrepareRequest(BaseModel):
    url: str
    mode: str = "video"
    quality: str = "best"
    format_id: Optional[str] = None


def run_download_to_temp(url: str, mode: str, quality: str, format_id: Optional[str]):
    if not url.startswith(("http://", "https://")):
        raise HTTPException(status_code=400, detail="Invalid URL")

    target_url = normalize_single_url(url)
    has_ffmpeg = find_ffmpeg() is not None
    tmp_dir = tempfile.mkdtemp(prefix="pvlm_")
    out_tpl = os.path.join(tmp_dir, "%(title).120s.%(ext)s")

    def build_cmd(fallback: bool = False, extra_client: Optional[str] = None, use_cookies: bool = True):
        cmd = base_ytdlp_args(extra_client, use_cookies) + ["--no-playlist", "-o", out_tpl]
        if fallback:
            cmd += ["-f", "ba/b" if mode == "audio" else "bv*+ba/b"]
        elif format_id:
            cmd += ["-f", format_id]
        elif mode == "audio":
            if has_ffmpeg:
                q_map = {"high": "0", "medium": "5", "low": "8"}
                cmd += ["-x", "--audio-format", "mp3", "--audio-quality", q_map.get(quality, "0")]
            else:
                cmd += ["-f", "ba[ext=m4a]/ba/b"]
        else:
            if has_ffmpeg:
                res_map = {
                    "1080": "bv*[height<=1080][ext=mp4]+ba[ext=m4a]/bv*[height<=1080]+ba/b",
                    "720": "bv*[height<=720][ext=mp4]+ba[ext=m4a]/bv*[height<=720]+ba/b",
                    "480": "bv*[height<=480][ext=mp4]+ba[ext=m4a]/bv*[height<=480]+ba/b",
                }
                fmt = res_map.get(quality, "bv*[ext=mp4]+ba[ext=m4a]/bv*+ba/b")
                cmd += ["-f", fmt, "--merge-output-format", "mp4"]
            else:
                res_map = {
                    "1080": "b[height<=1080][ext=mp4]/b[height<=1080]/b",
                    "720": "b[height<=720][ext=mp4]/b[height<=720]/b",
                    "480": "b[height<=480][ext=mp4]/b[height<=480]/b",
                }
                cmd += ["-f", res_map.get(quality, "b[ext=mp4]/b")]
        cmd.append(target_url)
        return cmd

    def cleanup_dir(d: str):
        for p in Path(d).glob("*"):
            try:
                p.unlink()
            except Exception:
                pass
        try:
            Path(d).rmdir()
        except Exception:
            pass

    has_cookies = Path(COOKIES_PATH).exists()
    dl_strategies = (
        [
            (False, "ios", False),
            (True, "web", True),
        ]
        if has_cookies
        else [
            (False, "ios", False),
            (True, "mweb", False),
        ]
    )
    proc = None
    last_err = ""
    for fallback, client, use_cookies in dl_strategies:
        try:
            proc = subprocess.run(
                build_cmd(fallback, client, use_cookies),
                capture_output=True,
                text=True,
                encoding="utf-8",
                errors="replace",
                timeout=45,
            )
            if proc.returncode == 0:
                break
            lines = [l for l in (proc.stderr or "").splitlines() if l.strip()]
            if lines:
                last_err = f"[{client}] {lines[-1]}"
        except subprocess.TimeoutExpired:
            last_err = f"[{client}] download timed out"
            proc = None
            continue

    files = [p for p in Path(tmp_dir).glob("*") if p.is_file() and not p.name.endswith(".part")]
    if not proc or proc.returncode != 0 or not files:
        cleanup_dir(tmp_dir)
        raise HTTPException(status_code=500, detail=last_err or "Download timed out or failed")

    target = files[0]
    return tmp_dir, str(target), safe_filename(target.name)


@app.post("/api/prepare")
def prepare_media(req: PrepareRequest):
    prune_expired_prepared()
    tmp_dir, file_path, clean_name = run_download_to_temp(
        req.url, req.mode, req.quality, req.format_id
    )
    token = uuid.uuid4().hex
    PREPARED_FILES[token] = (tmp_dir, file_path, clean_name, time.time())
    size_bytes = Path(file_path).stat().st_size
    return {"ok": True, "token": token, "filename": clean_name, "size": size_bytes}


@app.get("/api/file/{token}")
def serve_prepared_file(token: str, inline: bool = Query(False)):
    entry = PREPARED_FILES.get(token)
    if not entry or not Path(entry[1]).exists():
        raise HTTPException(status_code=404, detail="File expired or not found")
    _, file_path, clean_name, _ = entry
    mime, _ = mimetypes.guess_type(clean_name)
    if inline:
        return FileResponse(
            path=file_path,
            media_type=mime or "application/octet-stream",
        )
    return FileResponse(
        path=file_path,
        filename=clean_name,
        media_type=mime or "application/octet-stream",
    )


@app.get("/api/download")
def download_media(
    url: str = Query(...),
    mode: str = Query("video"),
    quality: str = Query("best"),
    format_id: Optional[str] = Query(None),
):
    tmp_dir, file_path, clean_name = run_download_to_temp(url, mode, quality, format_id)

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

    return FileResponse(
        path=file_path,
        filename=clean_name,
        media_type="application/octet-stream",
        background=BackgroundTask(cleanup),
    )
