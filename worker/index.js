const HEALTH_URL = "https://av-downloader.onrender.com/health";

export default {
  async fetch(request, env) {
    return env.ASSETS.fetch(request);
  },
  async scheduled(_controller, _env, ctx) {
    ctx.waitUntil(
      fetch(HEALTH_URL, { method: "GET" }).catch(() => {})
    );
  },
};
