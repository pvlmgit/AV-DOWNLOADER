const SUPABASE_URL = "https://mwbzlmlgwxdrjbfjfguq.supabase.co";
const SUPABASE_KEY = "sb_publishable_s70OdQer2bKBHq4CbOCNHQ_pv7SfbcF";
const IS_LOCAL = location.hostname === "localhost" || location.hostname === "127.0.0.1";
const DEFAULT_API_BASE = IS_LOCAL ? `http://${location.hostname}:8095` : "https://av-downloader.onrender.com";

const ACCENTS = [
  { name: "Rose Pink", dark: "#F43F5E", light: "#E11D48", darkSoft: "#3A1822", lightSoft: "#FFE4E6" },
  { name: "Cobalt Blue", dark: "#42A5F5", light: "#1976D2", darkSoft: "#1A2C3D", lightSoft: "#E3F0FD" },
  { name: "Emerald", dark: "#10B981", light: "#059669", darkSoft: "#112E26", lightSoft: "#D1FAE5" },
  { name: "Violet", dark: "#8B5CF6", light: "#7C3AED", darkSoft: "#271E42", lightSoft: "#EDE9FE" },
  { name: "Amber", dark: "#F59E0B", light: "#D97706", darkSoft: "#382912", lightSoft: "#FEF3C7" },
  { name: "Cyan", dark: "#06B6D4", light: "#0891B2", darkSoft: "#102E36", lightSoft: "#CFFAFE" },
];

const CHEV_RIGHT_SVG = `<svg class="ic chev-ic" viewBox="0 0 24 24"><polyline points="9 18 15 12 9 6"/></svg>`;

const SUN_SVG = `<circle cx="12" cy="12" r="4"/><path d="M12 2v2m0 16v2M4.93 4.93l1.41 1.41m11.32 11.32 1.41 1.41M2 12h2m16 0h2M6.34 17.66l-1.41 1.41M19.07 4.93l-1.41 1.41"/>`;
const MOON_SVG = `<path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z"/>`;
const STAR_SVG = `<svg class="ic" viewBox="0 0 24 24"><polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/></svg>`;

const state = {
  mode: "video",
  quality: "best",
  playlist: false,
  playlistTouched: false,
  apiBase:
    IS_LOCAL
      ? DEFAULT_API_BASE
      : (localStorage.getItem("pvlm_api_base") || "").replace("https://avdl-api.pvlm.site", "") ||
        DEFAULT_API_BASE,
  theme: localStorage.getItem("pvlm_theme") || "dark",
  accentIdx: Number(localStorage.getItem("pvlm_accent") || 0),
  fontSize: localStorage.getItem("pvlm_font") || "default",
  layoutSize: localStorage.getItem("pvlm_layout") || "standard",
  queue: [],
};

const $ = (id) => document.getElementById(id);

function isPlaylistUrl(url) {
  const u = (url || "").toLowerCase();
  return u.includes("/playlist") || (u.includes("list=") && !u.includes("list=rd"));
}

function escapeHtml(s) {
  return String(s).replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
}

let toastTimer = null;
function setStatus(msg, tone = "info", persist = false) {
  const el = $("toast");
  clearTimeout(toastTimer);
  if (!msg) {
    el.classList.add("hidden");
    return;
  }
  const isError = tone === true || tone === "error";
  const isSuccess = tone === "success";
  el.textContent = msg;
  el.classList.toggle("error", isError);
  el.classList.toggle("success", isSuccess);
  el.classList.remove("hidden");
  if (!persist) {
    toastTimer = setTimeout(() => el.classList.add("hidden"), 3500);
  }
}

function applyTheme() {
  const dark = state.theme === "dark";
  document.documentElement.setAttribute("data-theme", state.theme);
  document.documentElement.setAttribute("data-font", state.fontSize);
  document.documentElement.setAttribute("data-layout", state.layoutSize);
  const a = ACCENTS[state.accentIdx] || ACCENTS[0];
  document.documentElement.style.setProperty("--accent", dark ? a.dark : a.light);
  document.documentElement.style.setProperty("--accent-soft", dark ? a.darkSoft : a.lightSoft);
  $("rail-theme-ic").innerHTML = dark ? SUN_SVG : MOON_SVG;
  $("mob-theme-ic").innerHTML = dark ? SUN_SVG : MOON_SVG;
  $("rail-theme-label").textContent = dark ? "Light Mode" : "Dark Mode";
  $("sw-dark").setAttribute("aria-checked", String(dark));
  document.querySelectorAll("[data-font]").forEach((b) => b.classList.toggle("active", b.dataset.font === state.fontSize));
  document.querySelectorAll("[data-layout]").forEach((b) => b.classList.toggle("active", b.dataset.layout === state.layoutSize));
}

function renderQuality() {
  const row = $("quality-row");
  const opts =
    state.mode === "video"
      ? [["best", "Best"], ["1080", "1080p"], ["720", "720p"], ["480", "480p"]]
      : [["high", "High"], ["medium", "Medium"], ["low", "Low"]];
  if (!opts.some(([v]) => v === state.quality)) state.quality = opts[0][0];
  row.innerHTML = opts
    .map(([v, label]) => `<button class="q-chip ${state.quality === v ? "selected" : ""}" data-q="${v}" type="button">${label}</button>`)
    .join("");
  row.querySelectorAll(".q-chip").forEach((b) => {
    b.onclick = () => {
      state.quality = b.dataset.q;
      renderQuality();
    };
  });
}

function syncPlaylistUi() {
  const url = $("url-input").value.trim();
  const detected = isPlaylistUrl(url);
  if (detected && !state.playlistTouched) state.playlist = true;
  if (!url) {
    state.playlist = false;
    state.playlistTouched = false;
  }
  $("sw-playlist").setAttribute("aria-checked", String(state.playlist));
  $("playlist-label").textContent = detected ? "Playlist detected" : "Playlist mode";
  $("btn-download-text").textContent = state.playlist ? "Scan Playlist" : "Download";
}

function switchTab(tab) {
  document.querySelectorAll(".view").forEach((v) => v.classList.remove("active"));
  document.querySelectorAll("[data-tab]").forEach((b) => b.classList.toggle("active", b.dataset.tab === tab));
  $(`view-${tab}`).classList.add("active");
  window.scrollTo({ top: 0, behavior: "smooth" });
}

function haptic(ms = 10) {
  try {
    if (navigator.vibrate) navigator.vibrate(ms);
  } catch {}
}

function updateQueueBadges() {
  const activeCount = state.queue.filter(
    (q) => q.status.startsWith("Downloading") || q.status === "Waiting in queue"
  ).length;
  const badgeCount = activeCount > 0 ? activeCount : liveJob ? 1 : 0;
  ["rail-badge", "mob-badge"].forEach((id) => {
    $(id).textContent = String(badgeCount);
    $(id).classList.toggle("hidden", badgeCount === 0);
  });
  return activeCount;
}

function renderQueue() {
  const list = $("queue-list");
  const activeCount = updateQueueBadges();
  $("queue-count").textContent =
    activeCount > 0
      ? `${state.queue.length} task${state.queue.length === 1 ? "" : "s"} · ${activeCount} remaining`
      : `${state.queue.length} task${state.queue.length === 1 ? "" : "s"}`;

  if (!state.queue.length) {
    list.innerHTML = `<div class="empty-msg">No downloads in queue</div>`;
    return;
  }
  list.innerHTML = state.queue
    .map((q, i) => {
      const canPlay = q.status === "Completed" && q.playUrl;
      return `
      <div class="oneui-row ${i === state.queue.length - 1 ? "last" : ""}">
        <svg class="ic row-ic" viewBox="0 0 24 24"><path d="M12 3v12m-4-4 4 4 4-4M4 19h16"/></svg>
        <div class="row-copy">
          <div class="row-title" style="overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">${escapeHtml(q.title)}</div>
          <div class="row-sub">${escapeHtml(q.status)} · ${q.mode.toUpperCase()}</div>
        </div>
        ${
          canPlay
            ? `<button class="q-play-btn" data-play-idx="${i}" type="button"><svg class="ic" viewBox="0 0 24 24"><polygon points="6 4 20 12 6 20 6 4"/></svg><span>Play</span></button>`
            : ""
        }
      </div>`;
    })
    .join("");

  list.querySelectorAll(".q-play-btn").forEach((btn) => {
    btn.onclick = () => {
      const item = state.queue[Number(btn.dataset.playIdx)];
      if (item && item.playUrl) playQueueItem(item);
    };
  });
}

function formatTime(sec) {
  if (!isFinite(sec) || sec < 0) return "0:00";
  const m = Math.floor(sec / 60);
  const s = Math.floor(sec % 60);
  return `${m}:${s < 10 ? "0" : ""}${s}`;
}

const PLAY_SVG = `<polygon points="6 4 20 12 6 20 6 4"/>`;
const PAUSE_SVG = `<rect x="6" y="4" width="4" height="16"/><rect x="14" y="4" width="4" height="16"/>`;

function playQueueItem(item) {
  const isAudio =
    item.mode === "audio" || /\.(mp3|m4a|opus|ogg|wav|flac)$/i.test(item.title || "");
  if (!isAudio) {
    const audio = $("web-audio");
    if (audio && !audio.paused) audio.pause();
    openModal(`
      <h3 style="margin:0 0 4px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">${escapeHtml(item.title)}</h3>
      <video class="video-modal-player" controls autoplay playsinline src="${escapeHtml(item.playUrl)}"></video>
      <button id="vid-close" class="btn-secondary" style="width:100%;margin-top:14px;" type="button">Close</button>
    `);
    $("vid-close").onclick = closeModal;
    return;
  }

  const audio = $("web-audio");
  $("mp-title").textContent = item.title;
  $("mini-player").classList.remove("hidden");
  audio.src = item.playUrl;
  audio.play().catch(() => setStatus("Tap Play to start audio.", "info"));
  $("mp-toggle-ic").innerHTML = PAUSE_SVG;
}

function getApiBase() {
  return (state.apiBase || DEFAULT_API_BASE).replace(/\/+$/, "");
}

let activeAbort = null;
let progInterval = null;
let activeQueueItem = null;
let popupHiddenToQueue = false;
let liveJob = null;

function syncLiveQueueCard() {
  const card = $("queue-live-card");
  updateQueueBadges();
  if (!liveJob) {
    card.classList.add("hidden");
    return;
  }
  card.classList.remove("hidden");
  const total = Math.max(1, liveJob.total || 1);
  const overallPct =
    total > 1
      ? Math.min(99, Math.round((((liveJob.index - 1) + liveJob.pct / 100) / total) * 100))
      : liveJob.pct;
  $("ql-title").textContent = total > 1 ? `Overall Progress (${liveJob.index}/${total})` : liveJob.title;
  $("ql-step").textContent = liveJob.step;
  $("ql-fill").style.width = `${overallPct}%`;
  $("ql-pct").textContent = `${overallPct}%`;
  const rem = Math.max(1, liveJob.remaining || 1);
  $("ql-rem").textContent = liveJob.isScan
    ? "Scanning..."
    : `${rem} ${rem === 1 ? "file" : "files"} remaining`;
  $("ql-meta-right").textContent =
    total > 1 ? `File ${liveJob.index} of ${total}` : liveJob.isScan ? "Fetching metadata" : "Running in Queue";
}

function showProgressPopup(title, stepText, qItem = null, opts = {}) {
  clearInterval(progInterval);
  activeQueueItem = qItem;
  if (!opts.keepHidden) popupHiddenToQueue = false;
  let pct = 12;
  const total = opts.total || 1;
  const index = opts.index || 1;
  const remaining = Math.max(1, total - index + 1);
  liveJob = { title, step: stepText, pct, index, total, remaining, isScan: !!opts.isScan };

  $("prog-title").textContent = title;
  $("prog-step").textContent = stepText;
  $("prog-fill").style.width = `${pct}%`;
  $("prog-pct").textContent = `${pct}%`;
  if (!popupHiddenToQueue) {
    $("progress-backdrop").classList.remove("hidden");
  }
  syncLiveQueueCard();
  if (activeQueueItem) {
    activeQueueItem.progress = pct;
    activeQueueItem.status = `Downloading · ${pct}%`;
    renderQueue();
  }

  progInterval = setInterval(() => {
    pct = pct < 55 ? pct + 7 : pct < 85 ? pct + 3 : pct < 94 ? pct + 1 : 94;
    const step =
      pct >= 80
        ? "Finalizing file for your browser..."
        : pct >= 45
        ? "Downloading & converting media..."
        : stepText;
    if (liveJob) {
      liveJob.pct = pct;
      liveJob.step = opts.keepStep ? stepText : step;
      syncLiveQueueCard();
    }
    if (!popupHiddenToQueue) {
      $("prog-fill").style.width = `${pct}%`;
      $("prog-pct").textContent = `${pct}%`;
      if (!opts.keepStep) $("prog-step").textContent = step;
    }
    if (activeQueueItem) {
      activeQueueItem.progress = pct;
      activeQueueItem.status = `Downloading · ${pct}%`;
      renderQueue();
    }
  }, 900);
}

function hideProgressPopup(complete = false) {
  clearInterval(progInterval);
  activeQueueItem = null;
  liveJob = null;
  syncLiveQueueCard();
  if (complete && !popupHiddenToQueue) {
    $("prog-fill").style.width = "100%";
    $("prog-pct").textContent = "100%";
    $("prog-step").textContent = "Ready! Starting browser save...";
    setTimeout(() => $("progress-backdrop").classList.add("hidden"), 350);
  } else {
    $("progress-backdrop").classList.add("hidden");
  }
}

async function triggerDownload(url, title, mode = state.mode, quality = state.quality, formatId = "") {
  const base = getApiBase();
  const item = { id: Date.now() + Math.random(), title: title || url, mode, status: "Downloading · 12%", progress: 12 };
  state.queue.unshift(item);
  renderQueue();
  $("btn-download").disabled = true;

  activeAbort = new AbortController();
  showProgressPopup(
    mode === "audio" ? "Extracting MP3 Audio" : "Downloading MP4 Video",
    "Connecting to media source...",
    item
  );

  try {
    const res = await fetch(`${base}/api/prepare`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ url, mode, quality, format_id: formatId || null }),
      signal: activeAbort.signal,
    });
    const data = await res.json().catch(() => ({}));
    if (!res.ok || !data.token) {
      throw new Error(data.detail || `Server error (${res.status})`);
    }
    hideProgressPopup(true);

    const a = document.createElement("a");
    a.href = `${base}/api/file/${data.token}`;
    a.download = data.filename || "";
    document.body.appendChild(a);
    a.click();
    a.remove();

    const mb = data.size ? ` (${(data.size / 1048576).toFixed(1)} MB)` : "";
    item.title = data.filename || item.title;
    item.status = "Completed";
    item.playUrl = `${base}/api/file/${data.token}?inline=1`;
    renderQueue();
    setStatus(`Saved: ${item.title}${mb}`, "success");
  } catch (err) {
    hideProgressPopup(false);
    const canceled = err.name === "AbortError";
    item.status = canceled ? "Canceled" : `Failed: ${err.message}`;
    renderQueue();
    setStatus(canceled ? "Download canceled." : `Download failed: ${err.message}`, !canceled);
  } finally {
    activeAbort = null;
    $("btn-download").disabled = false;
  }
}

async function scanInfo(url, forcePlaylist) {
  const base = getApiBase();
  $("btn-download").disabled = true;
  $("btn-formats").disabled = true;
  activeAbort = new AbortController();
  showProgressPopup(
    forcePlaylist ? "Scanning Playlist" : "Loading Formats",
    forcePlaylist ? "Fetching playlist items..." : "Inspecting available streams...",
    null,
    { isScan: true }
  );
  try {
    const res = await fetch(`${base}/api/info`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ url, playlist: forcePlaylist }),
      signal: activeAbort.signal,
    });
    const data = await res.json();
    if (!res.ok) throw new Error(data.detail || "Extraction failed");
    hideProgressPopup(false);
    if (data.type === "playlist") openPlaylistModal(data);
    else openFormatsModal(data);
  } catch (err) {
    hideProgressPopup(false);
    const canceled = err.name === "AbortError";
    setStatus(canceled ? "Canceled." : (err.message || "Request failed"), !canceled);
  } finally {
    activeAbort = null;
    $("btn-download").disabled = false;
    $("btn-formats").disabled = false;
  }
}

let modalLocked = false;
function openModal(html) {
  $("modal-content").innerHTML = html;
  $("modal-backdrop").classList.remove("hidden");
}
function closeModal() {
  if (modalLocked) return;
  $("modal-backdrop").classList.add("hidden");
}

function openPlaylistModal(data) {
  const entries = data.entries || [];
  openModal(`
    <h3 style="margin:0 0 4px;">${escapeHtml(data.title || "Playlist")}</h3>
    <p class="caption" style="margin:0 0 14px;">${entries.length} items detected</p>
    <div style="display:flex;gap:8px;margin-bottom:10px;">
      <button id="pl-all" class="btn-soft" type="button">Select all</button>
      <button id="pl-none" class="btn-soft" type="button">Clear all</button>
    </div>
    <div style="max-height:46dvh;overflow-y:auto;">
      ${entries
        .map(
          (e, i) => `
        <label class="check-item">
          <input type="checkbox" class="pl-chk" data-idx="${i}" checked />
          <span>${e.index}. ${escapeHtml(e.title)}</span>
        </label>`
        )
        .join("")}
    </div>
    <div style="display:flex;gap:10px;margin-top:16px;">
      <button id="pl-close" class="btn-secondary" style="flex:1;" type="button">Close</button>
      <button id="pl-go" class="btn-primary" style="flex:1.5;" type="button">Download Selected</button>
    </div>
  `);
  $("pl-all").onclick = () => document.querySelectorAll(".pl-chk").forEach((c) => (c.checked = true));
  $("pl-none").onclick = () => document.querySelectorAll(".pl-chk").forEach((c) => (c.checked = false));
  $("pl-close").onclick = closeModal;
  $("pl-go").onclick = async () => {
    const picked = [...document.querySelectorAll(".pl-chk:checked")].map((c) => entries[Number(c.dataset.idx)]);
    if (!picked.length) {
      setStatus("Select at least one item.", "error");
      return;
    }
    closeModal();
    let okCount = 0;
    let canceled = false;
    popupHiddenToQueue = false;
    $("btn-download").disabled = true;

    const batchItems = picked.map((entry, idx) => ({
      id: Date.now() + idx + Math.random(),
      title: entry.title,
      mode: state.mode,
      status: "Waiting in queue",
      progress: 0,
    }));
    for (let i = batchItems.length - 1; i >= 0; i--) {
      state.queue.unshift(batchItems[i]);
    }
    renderQueue();

    for (let i = 0; i < picked.length; i++) {
      const entry = picked[i];
      const base = getApiBase();
      const qItem = batchItems[i];
      activeAbort = new AbortController();
      showProgressPopup(
        `Playlist (${i + 1} of ${picked.length})`,
        entry.title,
        qItem,
        { keepHidden: i > 0, keepStep: true, index: i + 1, total: picked.length }
      );
      try {
        const res = await fetch(`${base}/api/prepare`, {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ url: entry.url, mode: state.mode, quality: state.quality, format_id: null }),
          signal: activeAbort.signal,
        });
        const d = await res.json().catch(() => ({}));
        if (!res.ok || !d.token) throw new Error(d.detail || `Server error (${res.status})`);
        const a = document.createElement("a");
        a.href = `${base}/api/file/${d.token}`;
        a.download = d.filename || "";
        document.body.appendChild(a);
        a.click();
        a.remove();
        qItem.title = d.filename || qItem.title;
        qItem.status = "Completed";
        qItem.playUrl = `${base}/api/file/${d.token}?inline=1`;
        okCount++;
        renderQueue();
      } catch (err) {
        if (err.name === "AbortError") {
          qItem.status = "Canceled";
          for (let j = i + 1; j < batchItems.length; j++) {
            batchItems[j].status = "Canceled";
          }
          renderQueue();
          canceled = true;
          break;
        }
        qItem.status = `Failed: ${err.message}`;
        renderQueue();
      }
    }
    activeAbort = null;
    $("btn-download").disabled = false;
    hideProgressPopup(!canceled && okCount > 0);
    if (canceled) setStatus(`Canceled (${okCount}/${picked.length} saved).`);
    else if (okCount > 0) setStatus(`Saved ${okCount} of ${picked.length} playlist items.`, "success");
    else setStatus("Playlist download failed.", "error");
  };
}

function openFormatsModal(data) {
  const formats = data.formats || [];
  openModal(`
    <h3 style="margin:0 0 4px;">${escapeHtml(data.title || "Select Format")}</h3>
    <p class="caption" style="margin:0 0 12px;">${formats.length} available streams</p>
    <div style="max-height:50dvh;overflow-y:auto;">
      ${formats
        .map(
          (f, i) => `
        <button class="oneui-row fmt-pick ${i === formats.length - 1 ? "last" : ""}" data-fid="${escapeHtml(f.id)}" data-audio="${f.isAudioOnly}" type="button">
          <div class="row-copy">
            <div class="row-title">${f.isAudioOnly ? "Audio" : `${f.height || "Video"}p`} · ${escapeHtml(f.ext.toUpperCase())}</div>
            <div class="row-sub">${escapeHtml(f.note || f.id)}</div>
          </div>
          ${CHEV_RIGHT_SVG}
        </button>`
        )
        .join("")}
    </div>
    <button id="fmt-close" class="btn-secondary" style="width:100%;margin-top:14px;" type="button">Close</button>
  `);
  $("fmt-close").onclick = closeModal;
  document.querySelectorAll(".fmt-pick").forEach((btn) => {
    btn.onclick = () => {
      const fid = btn.dataset.fid;
      const mode = btn.dataset.audio === "true" ? "audio" : "video";
      closeModal();
      triggerDownload(data.url, data.title, mode, state.quality, fid);
    };
  });
}

function openDonateModal() {
  const tabs = [
    ["GCash", "assets/qr_gcash.png"],
    ["PayPal", "assets/qr_paypal.png"],
    ["RCBC", "assets/qr_rcbc.png"],
  ];
  let cur = 0;
  const render = () => {
    openModal(`
      <h3 style="margin:0 0 4px;">Buy Me a Coffee</h3>
      <p class="caption" style="margin:0 0 12px;">Scan a QR code below to support development.</p>
      <div class="seg-row" style="margin-bottom:12px;">
        ${tabs.map(([l], i) => `<button class="q-chip ${i === cur ? "selected" : ""}" data-qt="${i}" type="button">${l}</button>`).join("")}
      </div>
      <img class="qr-img" src="${tabs[cur][1]}" alt="${tabs[cur][0]} QR Code" />
      <button id="qr-close" class="btn-primary" style="width:100%;margin-top:14px;" type="button">Close</button>
    `);
    document.querySelectorAll("[data-qt]").forEach((b) => {
      b.onclick = () => {
        cur = Number(b.dataset.qt);
        render();
      };
    });
    $("qr-close").onclick = closeModal;
  };
  render();
}

function openFeedbackModal() {
  let stars = 5;
  const render = () => {
    openModal(`
      <h3 style="margin:0 0 4px;">Rate & Feedback</h3>
      <p class="caption" style="margin:0;">Share suggestions directly with the developer.</p>
      <div class="star-row">
        ${[1, 2, 3, 4, 5].map((i) => `<button class="star-btn ${i <= stars ? "on" : ""}" data-star="${i}" type="button">${STAR_SVG}</button>`).join("")}
      </div>
      <textarea id="fb-msg" class="modal-textarea" rows="3" placeholder="Write your feedback..."></textarea>
      <div style="display:flex;gap:10px;margin-top:14px;">
        <button id="fb-close" class="btn-secondary" style="flex:1;" type="button">Close</button>
        <button id="fb-send" class="btn-primary" style="flex:1;" type="button">Send</button>
      </div>
    `);
    document.querySelectorAll("[data-star]").forEach((b) => {
      b.onclick = () => {
        stars = Number(b.dataset.star);
        render();
      };
    });
    $("fb-close").onclick = closeModal;
    $("fb-send").onclick = async () => {
      $("fb-send").disabled = true;
      try {
        const ip = await fetch("https://api.ipify.org").then((r) => r.text()).catch(() => "");
        const res = await fetch(`${SUPABASE_URL}/rest/v1/app_feedback`, {
          method: "POST",
          headers: {
            apikey: SUPABASE_KEY,
            Accept: "application/json",
            "Content-Type": "application/json",
            Prefer: "return=minimal",
          },
          body: JSON.stringify({
            app_name: "AV DOWNLOADER (Web)",
            package_name: "com.pvlm.av.downloader.web",
            rating: stars,
            message: $("fb-msg").value.trim() || `Rated ${stars}/5 stars`,
            app_version: "2.0.0-web",
            device_model: navigator.platform || "Web",
            device_name: navigator.userAgent.slice(0, 60),
            ip_address: ip.trim(),
          }),
        });
        alert(res.ok ? "Thank you. Feedback saved." : "Could not send feedback right now.");
        closeModal();
      } catch {
        alert("Could not send feedback right now.");
        $("fb-send").disabled = false;
      }
    };
  };
  render();
}

function openExtensionModal() {
  openModal(`
    <h3 style="margin:0 0 4px;">Browser Extension</h3>
    <p class="caption" style="margin:0 0 14px;">Adds a floating MP4 / MP3 / Formats button directly on YouTube.</p>
    <a class="btn-primary" href="assets/pvlm-youtube-extension.zip" download="pvlm-youtube-extension.zip" style="text-decoration:none;width:100%;margin-bottom:14px;">
      <svg class="ic" viewBox="0 0 24 24"><path d="M12 3v12m-4-4 4 4 4-4M4 19h16"/></svg>
      <span>Download Extension (.zip)</span>
    </a>
    <div class="group-card" style="background:var(--bg-primary);margin-bottom:14px;">
      <div class="oneui-row">
        <span class="step-num">1</span>
        <div class="row-copy">
          <div class="row-title">Unzip the folder</div>
          <div class="row-sub">Extract pvlm-youtube-extension.zip anywhere on your PC</div>
        </div>
      </div>
      <div class="oneui-row">
        <span class="step-num">2</span>
        <div class="row-copy">
          <div class="row-title">Open Extensions page</div>
          <div class="row-sub">Go to chrome://extensions (or edge://extensions) &amp; enable Developer mode</div>
        </div>
      </div>
      <div class="oneui-row last">
        <span class="step-num">3</span>
        <div class="row-copy">
          <div class="row-title">Load unpacked</div>
          <div class="row-sub">Click Load unpacked and select the extracted folder</div>
        </div>
      </div>
    </div>
    <button id="ext-close" class="btn-secondary" style="width:100%;" type="button">Close</button>
  `);
  $("ext-close").onclick = closeModal;
}

function handleExternalAutoFormats(url) {
  if (!url) return;
  switchTab("home");
  $("url-input").value = url;
  state.playlistTouched = false;
  syncPlaylistUi();
  const isPurePlaylist = url.toLowerCase().includes("/playlist?list=");
  scanInfo(url, isPurePlaylist);
}

// Init
applyTheme();
renderQuality();
renderQueue();

window.addEventListener("message", (e) => {
  if (e.origin !== location.origin) return;
  if (e.data && e.data.type === "PVLM_EXT_AUTO_FORMATS" && e.data.url) {
    handleExternalAutoFormats(e.data.url);
  }
});

const SITE_PAUSED = false;
if (SITE_PAUSED) {
  modalLocked = true;
  $("modal-backdrop").style.backdropFilter = "blur(12px)";
  $("modal-backdrop").style.webkitBackdropFilter = "blur(12px)";
  $("modal-backdrop").style.background = "rgba(0, 0, 0, 0.82)";
  openModal(`
    <div style="text-align:center;padding:8px 4px;">
      <div class="prog-ring" style="margin-bottom:14px;">
        <svg class="ic" viewBox="0 0 24 24" width="26" height="26"><circle cx="12" cy="12" r="10"/><line x1="10" y1="15" x2="10" y2="9"/><line x1="14" y1="15" x2="14" y2="9"/></svg>
      </div>
      <h3 style="margin:0 0 8px;font-size:21px;">Development Paused</h3>
      <p class="caption" style="margin:0 0 18px;font-size:14px;line-height:1.55;">
        AV DOWNLOADER Web is temporarily paused while development and server upgrades are on hold. Please check back later.
      </p>
      <a class="btn-primary" href="https://github.com/pvlmgit/AV-DOWNLOADER/releases/latest" target="_blank" rel="noopener" style="text-decoration:none;width:100%;">
        <svg class="ic" viewBox="0 0 24 24"><path d="M12 3v12m-4-4 4 4 4-4M4 19h16"/></svg>
        <span>Download Android App</span>
      </a>
    </div>
  `);
} else {
  const initialUrlParam = new URLSearchParams(location.search).get("url");
  if (initialUrlParam) {
    try {
      history.replaceState(null, "", "/");
    } catch {}
    handleExternalAutoFormats(initialUrlParam);
  }
}

$("accent-dots").innerHTML = ACCENTS.map(
  (a, i) => `<button class="accent-dot ${i === state.accentIdx ? "selected" : ""}" data-a="${i}" style="background:${a.dark}" title="${a.name}" type="button"></button>`
).join("");
document.querySelectorAll(".accent-dot").forEach((d) => {
  d.onclick = () => {
    state.accentIdx = Number(d.dataset.a);
    localStorage.setItem("pvlm_accent", String(state.accentIdx));
    document.querySelectorAll(".accent-dot").forEach((x) => x.classList.remove("selected"));
    d.classList.add("selected");
    applyTheme();
  };
});

document.querySelectorAll("[data-font]").forEach((b) => {
  b.onclick = () => {
    state.fontSize = b.dataset.font;
    localStorage.setItem("pvlm_font", state.fontSize);
    applyTheme();
  };
});
document.querySelectorAll("[data-layout]").forEach((b) => {
  b.onclick = () => {
    state.layoutSize = b.dataset.layout;
    localStorage.setItem("pvlm_layout", state.layoutSize);
    applyTheme();
  };
});

const toggleTheme = () => {
  state.theme = state.theme === "dark" ? "light" : "dark";
  localStorage.setItem("pvlm_theme", state.theme);
  applyTheme();
};
$("rail-theme-btn").onclick = toggleTheme;
$("mob-theme-btn").onclick = toggleTheme;
$("sw-dark").onclick = toggleTheme;

document.querySelectorAll("[data-tab]").forEach((b) => (b.onclick = () => switchTab(b.dataset.tab)));
document.querySelectorAll(".mode-row").forEach((r) => {
  r.onclick = () => {
    state.mode = r.dataset.mode;
    document.querySelectorAll(".mode-row").forEach((x) => x.classList.toggle("selected", x === r));
    renderQuality();
  };
});

$("url-input").addEventListener("input", syncPlaylistUi);
$("sw-playlist").onclick = () => {
  state.playlist = !state.playlist;
  state.playlistTouched = true;
  syncPlaylistUi();
};

$("btn-paste").onclick = async () => {
  try {
    const text = await navigator.clipboard.readText();
    if (text) {
      $("url-input").value = text.trim();
      state.playlistTouched = false;
      syncPlaylistUi();
    }
  } catch {
    setStatus("Clipboard blocked by browser — paste with Ctrl+V.", true);
  }
};

$("btn-formats").onclick = () => {
  const url = $("url-input").value.trim();
  if (!url) return setStatus("Paste a URL first.", true);
  scanInfo(url, false);
};

$("btn-download").onclick = () => {
  const url = $("url-input").value.trim();
  if (!url) return setStatus("Paste a URL first.", true);
  if (state.playlist) scanInfo(url, true);
  else triggerDownload(url, url);
};

$("btn-clear-queue").onclick = () => {
  state.queue = state.queue.filter(
    (q) => q.status.startsWith("Downloading") || q.status === "Waiting in queue"
  );
  renderQueue();
};

$("btn-open-donate").onclick = openDonateModal;
$("btn-open-feedback").onclick = openFeedbackModal;
$("btn-nav-extension").onclick = openExtensionModal;
$("btn-mob-extension").onclick = openExtensionModal;
$("toast").onclick = () => setStatus("");
const cancelActiveJob = () => {
  if (activeAbort) activeAbort.abort();
  hideProgressPopup(false);
};
$("btn-prog-hide").onclick = () => {
  popupHiddenToQueue = true;
  $("progress-backdrop").classList.add("hidden");
  syncLiveQueueCard();
  setStatus("Moved to Queue — track live progress & remaining files in the Queue tab.", "success");
};
$("btn-prog-cancel").onclick = cancelActiveJob;
$("btn-queue-cancel").onclick = cancelActiveJob;

// Built-in Audio Player controls
const webAudio = $("web-audio");
$("mp-toggle").onclick = () => {
  if (webAudio.paused) {
    webAudio.play().catch(() => {});
  } else {
    webAudio.pause();
  }
};
webAudio.addEventListener("play", () => ($("mp-toggle-ic").innerHTML = PAUSE_SVG));
webAudio.addEventListener("pause", () => ($("mp-toggle-ic").innerHTML = PLAY_SVG));
webAudio.addEventListener("ended", () => ($("mp-toggle-ic").innerHTML = PLAY_SVG));
webAudio.addEventListener("timeupdate", () => {
  const dur = webAudio.duration || 0;
  const cur = webAudio.currentTime || 0;
  $("mp-time").textContent = `${formatTime(cur)} / ${formatTime(dur)}`;
  if (dur > 0) $("mp-seek").value = String((cur / dur) * 100);
});
$("mp-seek").addEventListener("input", () => {
  const dur = webAudio.duration || 0;
  if (dur > 0) webAudio.currentTime = (Number($("mp-seek").value) / 100) * dur;
});
$("mp-close").onclick = () => {
  webAudio.pause();
  webAudio.removeAttribute("src");
  $("mini-player").classList.add("hidden");
};
document.addEventListener("click", (e) => {
  if (e.target.closest("button, a, [role='switch']")) haptic(10);
});
$("modal-backdrop").onclick = (e) => {
  if (e.target === $("modal-backdrop")) closeModal();
};

// Real Phone Screenshot Carousel (APK page)
let ssIdx = 0;
const ssCount = 8;
function showScreenshot(idx) {
  ssIdx = (idx + ssCount) % ssCount;
  document.querySelectorAll(".mock-dot").forEach((b) => b.classList.toggle("active", Number(b.dataset.go) === ssIdx));
  document.querySelectorAll(".ss-img").forEach((img) => img.classList.toggle("active", Number(img.dataset.ss) === ssIdx));
}
document.querySelectorAll(".mock-dot").forEach((btn) => {
  btn.onclick = () => showScreenshot(Number(btn.dataset.go));
});
$("ss-prev").onclick = () => showScreenshot(ssIdx - 1);
$("ss-next").onclick = () => showScreenshot(ssIdx + 1);
