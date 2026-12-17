(() => {
  const API_BASE = "https://av-downloader.onrender.com";
  const WEB_APP = "https://avdl.pvlm.site";

  let mode = "video"; // "video" | "audio"
  let busy = false;
  let toastTimer = null;

  try {
    chrome.storage?.local?.get(["pvlm_mode"], (r) => {
      if (r && (r.pvlm_mode === "video" || r.pvlm_mode === "audio")) {
        mode = r.pvlm_mode;
        updateModeBtn();
      }
    });
  } catch {}

  function isMediaPage() {
    const u = location.href;
    return u.includes("/watch?v=") || u.includes("/shorts/") || u.includes("/playlist?list=");
  }

  function showToast(msg, tone = "") {
    let el = document.getElementById("pvlm-ext-toast");
    if (!el) {
      el = document.createElement("div");
      el.id = "pvlm-ext-toast";
      document.body.appendChild(el);
    }
    clearTimeout(toastTimer);
    el.textContent = msg;
    el.className = tone ? `pvlm-${tone}` : "";
    el.style.display = "block";
    toastTimer = setTimeout(() => {
      el.style.display = "none";
    }, 3800);
  }

  const root = document.createElement("div");
  root.id = "pvlm-fab-root";
  root.className = "pvlm-hidden";
  root.innerHTML = `
    <button id="pvlm-btn-mode" class="pvlm-pill" type="button" title="Toggle MP4 / MP3">
      <svg class="pvlm-ic" viewBox="0 0 24 24"><circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 1 1-4 0v-.09a1.65 1.65 0 0 0-1-1.51 1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 1 1 0-4h.09a1.65 1.65 0 0 0 1.51-1 1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 1.82.33h.01a1.65 1.65 0 0 0 1-1.51V3a2 2 0 1 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82v.01a1.65 1.65 0 0 0 1.51 1H21a2 2 0 1 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z"/></svg>
      <span id="pvlm-mode-lbl">MP4</span>
    </button>
    <button id="pvlm-btn-open" class="pvlm-pill pvlm-outline" type="button" title="Open in PVLM Web App">
      <svg class="pvlm-ic" viewBox="0 0 24 24"><path d="M18 13v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h6"/><polyline points="15 3 21 3 21 9"/><line x1="10" y1="14" x2="21" y2="3"/></svg>
      <span>Formats</span>
    </button>
    <button id="pvlm-btn-dl" class="pvlm-pill pvlm-primary" type="button">
      <svg class="pvlm-ic" viewBox="0 0 24 24"><path d="M12 3v12m-4-4 4 4 4-4M4 19h16"/></svg>
      <span id="pvlm-dl-lbl">Download</span>
    </button>
  `;
  document.body.appendChild(root);

  function updateModeBtn() {
    const lbl = document.getElementById("pvlm-mode-lbl");
    if (lbl) lbl.textContent = mode === "audio" ? "MP3" : "MP4";
  }

  function syncVisibility() {
    root.classList.toggle("pvlm-hidden", !isMediaPage());
  }

  document.getElementById("pvlm-btn-mode").onclick = () => {
    mode = mode === "video" ? "audio" : "video";
    updateModeBtn();
    try { chrome.storage?.local?.set({ pvlm_mode: mode }); } catch {}
    showToast(`Quick format set to ${mode === "audio" ? "MP3 Audio" : "MP4 Video"}`);
  };

  document.getElementById("pvlm-btn-open").onclick = () => {
    const targetUrl = location.href;
    const openSite = () => window.open(`${WEB_APP}/`, "_blank", "noopener");
    try {
      if (chrome.storage?.local) {
        chrome.storage.local.set(
          { pvlm_pending_url: targetUrl, pvlm_pending_ts: Date.now() },
          openSite
        );
        return;
      }
    } catch {}
    openSite();
  };

  document.getElementById("pvlm-btn-dl").onclick = async () => {
    if (busy) return;
    busy = true;
    const btn = document.getElementById("pvlm-btn-dl");
    const lbl = document.getElementById("pvlm-dl-lbl");
    btn.disabled = true;
    lbl.textContent = "Preparing...";
    showToast(`Preparing ${mode === "audio" ? "MP3" : "MP4"} download...`);
    try {
      const res = await fetch(`${API_BASE}/api/prepare`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          url: location.href,
          mode,
          quality: mode === "audio" ? "high" : "best",
          format_id: null,
        }),
      });
      const data = await res.json().catch(() => ({}));
      if (!res.ok || !data.token) throw new Error(data.detail || `Error (${res.status})`);

      const a = document.createElement("a");
      a.href = `${API_BASE}/api/file/${data.token}`;
      a.download = data.filename || "";
      document.body.appendChild(a);
      a.click();
      a.remove();

      const mb = data.size ? ` (${(data.size / 1048576).toFixed(1)} MB)` : "";
      showToast(`Saved: ${data.filename || "media"}${mb}`, "ok");
    } catch (err) {
      showToast(`Failed: ${err.message}`, "err");
    } finally {
      busy = false;
      btn.disabled = false;
      lbl.textContent = "Download";
    }
  };

  syncVisibility();
  setInterval(syncVisibility, 900);
})();
