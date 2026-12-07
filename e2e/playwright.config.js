// Testy w przeglądarce (R-61). Serwer musi już działać — w CI to kontener z obrazu Dockera, lokalnie np.:
//   ADMIN_PASSWORD=haslo12345 java -jar server/target/nauka-server.jar   (na świeżej bazie)
//   cd e2e && E2E_ADMIN_PASSWORD=haslo12345 npx playwright test
// Testy idą po kolei na jednej bazie: uczeń → rodzic ustawia cel → nauka → powtórka i seria → kopie.
const { defineConfig } = require("@playwright/test");

module.exports = defineConfig({
  testDir: "tests",
  fullyParallel: false,
  workers: 1,
  retries: 0,
  timeout: 60_000,
  reporter: process.env.CI ? [["list"], ["html", { open: "never" }]] : "list",
  use: {
    baseURL: process.env.E2E_URL || "http://localhost:8080",
    viewport: { width: 420, height: 900 },
    trace: "off",
    screenshot: "only-on-failure",
    launchOptions: process.env.E2E_CHROMIUM ? { executablePath: process.env.E2E_CHROMIUM } : {}
  }
});
