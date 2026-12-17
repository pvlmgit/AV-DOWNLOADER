(() => {
  try {
    chrome.storage?.local?.get(["pvlm_pending_url", "pvlm_pending_ts"], (res) => {
      if (!res || !res.pvlm_pending_url) return;
      const age = Date.now() - (res.pvlm_pending_ts || 0);
      chrome.storage.local.remove(["pvlm_pending_url", "pvlm_pending_ts"]);
      if (age > 60000) return;

      const send = () => {
        window.postMessage(
          { type: "PVLM_EXT_AUTO_FORMATS", url: res.pvlm_pending_url },
          location.origin
        );
      };
      if (document.readyState === "complete") {
        setTimeout(send, 120);
      } else {
        window.addEventListener("load", () => setTimeout(send, 120), { once: true });
      }
    });
  } catch {}
})();
