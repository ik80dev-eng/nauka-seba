// Testy end-to-end (R-57). Serwer musi już działać: BASE_URL (domyślnie http://localhost:8080),
// hasło rodzica w ADMIN_PASSWORD. Uruchomienie: npm install && npx playwright install chromium && npm test
const { defineConfig, devices } = require("@playwright/test");

module.exports = defineConfig({
  testDir: "tests",
  timeout: 90_000,
  expect: { timeout: 15_000 },
  workers: 1,            // jedna baza, scenariusze po kolei
  retries: 0,
  reporter: [["list"], ["html", { open: "never" }]],
  use: {
    baseURL: process.env.BASE_URL || "http://localhost:8080",
    locale: "pl-PL",
    trace: "retain-on-failure",
    screenshot: "only-on-failure",
    ...devices["Pixel 7"],   // telefon, jak u Sebastiana; panel rodzica też musi się na nim obsługiwać
  },
});
