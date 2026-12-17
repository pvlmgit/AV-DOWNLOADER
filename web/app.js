const SUPABASE_URL = "https://mwbzlmlgwxdrjbfjfguq.supabase.co";
const SUPABASE_KEY = "sb_publishable_s70OdQer2bKBHq4CbOCNHQ_pv7SfbcF";

const ACCENTS = [
  { name: "Cobalt", color: "#2F80ED", soft: "#1A2C3D" },
  { name: "Emerald", color: "#10B981", soft: "#112E26" },
  { name: "Violet", color: "#8B5CF6", soft: "#271E42" },
  { name: "Rose", color: "#F43F5E", soft: "#3A1822" },
  { name: "Amber", color: "#F59E0B", soft: "#382912" },
  { name: "Cyan", color: "#06B6D4", soft: "#102E36" },
];

const DEFAULT_API_BASE = "https://av-downloader.onrender.com";

const state = {
  mode: "video",
  quality: "best",
  apiBase: localStorage.getItem("pvlm_api_base") || DEFAULT_API_BASE,
  theme: localStorage.getItem("pvlm_theme") || "dark",
  accentIdx: Number(localStorage.getItem("pvlm_accent") || 0),
  queue: [],
  tracks: [],
};

const $ = (id) => document.getElementById(id);

function isPlaylistUrl(url) {
  const u = (url || "").toLowerCase();
  return u.includes("/playlist") || (u.includes("list=") && !u.includes("list=rd"));
}

function applyTheme() {
  document.documentElement.setAttribute("data-theme", state.theme);
  $("btn-theme-toggle").textContent = state.theme === "dark" ? "☀" : "☾";
  const a = ACCENTS[state.accentIdx] || ACCENTS[0];
  document.documentElement.style.setProperty("--accent", a.color);
  document.documentElement.style.setProperty("--accent-soft", state.theme === "dark" ? a.soft : "#E3F0FD");
}

function renderQualityChips() {
  const row = $("quality-row");
  const opts =
    state.mode === "video"
      ? [["best", "Best"], ["1080", "1080p"], ["720", "720p"], ["480", "480p"]]
      : [["high", "High"], ["medium", "Medium"], ["low", "Low"]];
  if (!opts.some(([v]) => v === state.quality)) state.quality = opts[0][0];
  row.innerHTML = opts
    .map(
      ([v, label]) =>
        `<button class="q-chip ${state.quality === v ? "selected" : ""}" data-q="${v}">${label}</button>`
    )
    .join("");
  row.querySelectorAll(".q-chip").forEach((btn) => {
    btn.onclick = () => {
      state.quality = btn.dataset.q;
      renderQualityChips();
    };
  });
}

function syncPlaylistUi() {
  const url = $("url-input").value.trim();
  const detected = isPlaylistUrl(url);
  const chk = $("chk-playlist");
  const row = $("playlist-row");
  if (detected && !chk.dataset.userTouched) chk.checked = true;
  if (!url) {
    chk.checked = false;
    delete chk.dataset.userTouched;
  }
  row.classList.toggle("detected", chk.checked || detected);
  $("playlist-label").textContent = detected ? "Playlist detected · Scan items" : "Playlist mode";
  $("btn-download").textContent = chk.checked ? "Scan Playlist" : "Download";
}

function requireApiBase() {
  const base = state.apiBase.replace(/\/+$/, "");
  if (!base) {
    $("status-line").textContent = "Set your Render API URL in Settings first.";
    switchTab("settings");
    return null;
  }
  return base;
}

function renderQueue() {
  const list = $("queue-list");
  const activeCount = state.queue.filter((q) => q.status === "Downloading").length;
  $("queue-count").textContent = `${state.queue.length} task${state.queue.length === 1 ? "" : "s"}`;
  const badge = $("nav-badge");
  badge.textContent = String(activeCount);
  badge.classList.toggle("hidden", activeCount === 0);

  if (!state.queue.length) {
    list.className = "group-card empty-state";
    list.textContent = "Queue is empty";
    return;
  }
  list.className = "group-card";
  list.innerHTML = state.queue
    .map(
      (q) => `
      <div class="list-row">
        <div style="min-width:0;flex:1;">
          <div class="row-title" style="overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">${escapeHtml(q.title)}</div>
          <div class="row-sub">${escapeHtml(q.status)} · ${q.mode.toUpperCase()}</div>
        </div>
      </div>`
    )
    .join("");
}

function triggerDownload(url, title, mode = state.mode, quality = state.quality, formatId = "") {
  const base = requireApiBase();
  if (!base) return;
  const item = { id: Date.now() + Math.random(), title: title || url, mode, status: "Downloading" };
  state.queue.unshift(item);
  renderQueue();

  const qs = new URLSearchParams({ url, mode, quality });
  if (formatId) qs.set("format_id", formatId);
  const dlUrl = `${base}/api/download?${qs.toString()}`;
  const a = document.createElement("a");
  a.href = dlUrl;
  a.target = "_blank";
  a.rel = "noopener";
  document.body.appendChild(a);
  a.click();
  a.remove();

  $("status-line").textContent = `Started ${mode.toUpperCase()} download…`;
  setTimeout(() => {
    item.status = "Sent to browser";
    renderQueue();
  }, 2500);
}

async function scanInfo(url, forcePlaylist) {
  const base = requireApiBase();
  if (!base) return;
  $("status-line").textContent = forcePlaylist ? "Scanning playlist…" : "Loading formats…";
  $("btn-download").disabled = true;
  try {
    const res = await fetch(`${base}/api/info`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ url, playlist: forcePlaylist }),
    });
    const data = await res.json();
    if (!res.ok) throw new Error(data.detail || "Failed to fetch info");
    $("status-line").textContent = "";
    if (data.type === "playlist") openPlaylistModal(data);
    else openFormatsModal(data);
  } catch (err) {
    $("status-line").textContent = `Error: ${err.message}`;
  } finally {
    $("btn-download").disabled = false;
  }
}

function openModal(html) {
  $("modal-content").innerHTML = html;
  $("modal-backdrop").classList.remove("hidden");
}
function closeModal() {
  $("modal-backdrop").classList.add("hidden");
}

function openPlaylistModal(data) {
  const entries = data.entries || [];
  openModal(`
    <h3 style="margin:0 0 4px;">${escapeHtml(data.title || "Playlist")}</h3>
    <p class="row-sub" style="margin:0 0 12px;">${entries.length} items detected</p>
    <div style="display:flex;gap:8px;margin-bottom:10px;">
      <button id="pl-all" class="pill-soft">Select all</button>
      <button id="pl-none" class="pill-soft">Clear all</button>
    </div>
    <div id="pl-items" style="max-height:46dvh;overflow-y:auto;">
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
    <div class="action-row">
      <button id="pl-close" class="btn-outline">Close</button>
      <button id="pl-go" class="btn-primary">Download Selected</button>
    </div>
  `);
  $("pl-all").onclick = () => document.querySelectorAll(".pl-chk").forEach((c) => (c.checked = true));
  $("pl-none").onclick = () => document.querySelectorAll(".pl-chk").forEach((c) => (c.checked = false));
  $("pl-close").onclick = closeModal;
  $("pl-go").onclick = () => {
    const picked = [...document.querySelectorAll(".pl-chk:checked")].map((c) => entries[Number(c.dataset.idx)]);
    closeModal();
    picked.forEach((item, idx) => {
      setTimeout(() => triggerDownload(item.url, item.title), idx * 900);
    });
  };
}

function openFormatsModal(data) {
  const formats = data.formats || [];
  openModal(`
    <h3 style="margin:0 0 4px;">${escapeHtml(data.title || "Select Format")}</h3>
    <p class="row-sub" style="margin:0 0 12px;">${formats.length} formats</p>
    <div style="max-height:52dvh;overflow-y:auto;">
      ${formats
        .map(
          (f) => `
        <button class="list-row fmt-pick" data-fid="${escapeHtml(f.id)}" data-audio="${f.isAudioOnly}">
          <span>${f.isAudioOnly ? "Audio" : `${f.height || ""}p`} · ${escapeHtml(f.ext.toUpperCase())} ${escapeHtml(f.note)}</span>
          <span class="chev">⬇</span>
        </button>`
        )
        .join("")}
    </div>
    <div class="action-row"><button id="fmt-close" class="btn-outline" style="width:100%;">Close</button></div>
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
      <h3 style="margin:0 0 6px;">Buy Me a Coffee</h3>
      <p class="row-sub" style="margin:0;">Scan a QR code below to support the developer.</p>
      <div class="qr-tabs">
        ${tabs
          .map(
            ([label], i) =>
              `<button class="q-chip ${i === cur ? "selected" : ""}" data-qtab="${i}">${label}</button>`
          )
          .join("")}
      </div>
      <img class="qr-img" src="${tabs[cur][1]}" alt="${tabs[cur][0]} QR" />
      <div class="action-row"><button id="qr-close" class="btn-primary">Close</button></div>
    `);
    document.querySelectorAll("[data-qtab]").forEach((b) => {
      b.onclick = () => {
        cur = Number(b.dataset.qtab);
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
      <h3 style="margin:0 0 6px;">Rate & Feedback</h3>
      <div style="display:flex;gap:8px;justify-content:center;font-size:28px;margin:10px 0;">
        ${[1, 2, 3, 4, 5]
          .map((i) => `<span data-star="${i}" style="cursor:pointer;color:${i <= stars ? "#F59E0B" : "#666"};">★</span>`)
          .join("")}
      </div>
      <textarea id="fb-msg" rows="3" placeholder="Write feedback or suggestion…"></textarea>
      <div class="action-row">
        <button id="fb-close" class="btn-outline">Close</button>
        <button id="fb-send" class="btn-primary">Send</button>
      </div>
    `);
    document.querySelectorAll("[data-star]").forEach((s) => {
      s.onclick = () => {
        stars = Number(s.dataset.star);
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
            app_name: "PVLM AV DOWNLOADER (Web)",
            package_name: "com.pvlm.av.downloader.web",
            rating: stars,
            message: $("fb-msg").value.trim() || `Rated ${stars}/5 stars`,
            app_version: "2.0.0-web",
            device_model: navigator.platform || "Web",
            device_name: navigator.userAgent.slice(0, 60),
            ip_address: ip.trim(),
          }),
        });
        alert(res.ok ? "Thank you! Feedback saved." : "Could not send feedback right now.");
        closeModal();
      } catch {
        alert("Could not send feedback right now.");
        $("fb-send").disabled = false;
      }
    };
  };
  render();
}

function switchTab(tab) {
  document.querySelectorAll(".view").forEach((v) => v.classList.remove("active"));
  document.querySelectorAll(".nav-item").forEach((b) => b.classList.remove("active"));
  $(`view-${tab}`).classList.add("active");
  document.querySelector(`.nav-item[data-tab="${tab}"]`).classList.add("active");
}

function escapeHtml(s) {
  return String(s).replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
}

// Init
applyTheme();
renderQualityChips();
renderQueue();
$("api-url-input").value = state.apiBase;

$("accent-dots").innerHTML = ACCENTS.map(
  (a, i) => `<button class="accent-dot ${i === state.accentIdx ? "selected" : ""}" data-a="${i}" style="background:${a.color}" title="${a.name}"></button>`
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

$("btn-theme-toggle").onclick = () => {
  state.theme = state.theme === "dark" ? "light" : "dark";
  localStorage.setItem("pvlm_theme", state.theme);
  applyTheme();
};

document.querySelectorAll(".nav-item").forEach((b) => (b.onclick = () => switchTab(b.dataset.tab)));
document.querySelectorAll(".mode-card").forEach((card) => {
  card.onclick = () => {
    state.mode = card.dataset.mode;
    document.querySelectorAll(".mode-card").forEach((c) => c.classList.remove("selected"));
    card.classList.add("selected");
    renderQualityChips();
  };
});

$("url-input").addEventListener("input", syncPlaylistUi);
$("chk-playlist").addEventListener("change", () => {
  $("chk-playlist").dataset.userTouched = "1";
  syncPlaylistUi();
});

$("btn-paste").onclick = async () => {
  try {
    const text = await navigator.clipboard.readText();
    if (text) {
      $("url-input").value = text.trim();
      delete $("chk-playlist").dataset.userTouched;
      syncPlaylistUi();
    }
  } catch {
    $("status-line").textContent = "Clipboard access denied — paste manually.";
  }
};

$("btn-formats").onclick = () => {
  const url = $("url-input").value.trim();
  if (!url) return ($("status-line").textContent = "Paste a link first.");
  scanInfo(url, false);
};

$("btn-download").onclick = () => {
  const url = $("url-input").value.trim();
  if (!url) return ($("status-line").textContent = "Paste a link first.");
  if ($("chk-playlist").checked) scanInfo(url, true);
  else triggerDownload(url, url);
};

$("btn-clear-queue").onclick = () => {
  state.queue = state.queue.filter((q) => q.status === "Downloading");
  renderQueue();
};

$("btn-save-api").onclick = () => {
  state.apiBase = $("api-url-input").value.trim().replace(/\/+$/, "");
  localStorage.setItem("pvlm_api_base", state.apiBase);
  alert("API URL saved.");
};

$("btn-open-donate").onclick = openDonateModal;
$("btn-open-feedback").onclick = openFeedbackModal;
$("modal-backdrop").onclick = (e) => {
  if (e.target === $("modal-backdrop")) closeModal();
};

// Local Audio Player + Live Lyrics (LRCLIB)
$("local-audio-input").onchange = (e) => {
  const files = [...(e.target.files || [])];
  if (!files.length) return;
  state.tracks = files.map((f) => ({ name: f.name.replace(/\.[^.]+$/, ""), url: URL.createObjectURL(f) }));
  const playIdx = (i) => {
    const t = state.tracks[i];
    if (!t) return;
    $("player-title").textContent = t.name;
    $("player-artist").textContent = "Local Audio";
    $("audio-el").src = t.url;
    $("audio-el").play().catch(() => {});
    $("lyrics-box").classList.add("hidden");
  };
  $("music-list").innerHTML = state.tracks
    .map((t, i) => `<button class="list-row" data-ti="${i}"><span>♫ ${escapeHtml(t.name)}</span><span class="chev">▶</span></button>`)
    .join("");
  document.querySelectorAll("[data-ti]").forEach((b) => (b.onclick = () => playIdx(Number(b.dataset.ti))));
  playIdx(0);
};

$("btn-lyrics").onclick = async () => {
  const title = $("player-title").textContent;
  if (!title || title === "No track selected") return;
  const box = $("lyrics-box");
  box.classList.remove("hidden");
  box.textContent = "Fetching lyrics…";
  try {
    const q = encodeURIComponent(title.replace(/\([^)]*\)|\[[^\]]*\]/g, "").trim());
    const arr = await fetch(`https://lrclib.net/api/search?q=${q}`).then((r) => r.json());
    const hit = arr.find((x) => x.plainLyrics || x.syncedLyrics);
    box.textContent = hit ? (hit.plainLyrics || hit.syncedLyrics.replace(/\[[^\]]+\]/g, "")) : "No lyrics found.";
  } catch {
    box.textContent = "Could not fetch lyrics.";
  }
};
