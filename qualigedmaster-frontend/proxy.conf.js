/**
 * Order matters: first matching context wins. `/api` must not catch `/api/v1`
 * (some tooling sorts JSON proxy keys alphabetically, which breaks `/api/v1`).
 */
module.exports = [
  {
    context: ["/api/v1"],
    target: "http://localhost:8088",
    secure: false,
    changeOrigin: true,
    logLevel: "debug",
  },
  {
    context: ["/api"],
    target: "http://localhost:8080",
    secure: false,
    changeOrigin: true,
    logLevel: "debug",
  },
];
