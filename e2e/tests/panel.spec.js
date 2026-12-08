// R-34: wylogowanie z panelu rodzica (błąd w 1.12.2–1.13.0: przycisk nic nie robił).
const { test, expect } = require("@playwright/test");
const h = require("./pomocnicze");

test("rodzic się wylogowuje → panel znowu wymaga logowania", async ({ page }) => {
  await h.zalogujRodzica(page);
  await page.click("#logout");
  await expect(page).toHaveURL(/\/$/);
  await page.goto("/admin");
  await expect(page.locator("#password")).toBeVisible();
  const r = await page.request.get("/api/samouczki/wszystkie", { maxRedirects: 0 });
  expect(r.status()).toBe(302);
});
