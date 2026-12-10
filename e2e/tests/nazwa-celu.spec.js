// R-68: nazwa celu układa się z zaznaczonych zestawów, dopóki rodzic nie wpisze własnej.
const { test, expect } = require("./fixtury");
const h = require("./pomocnicze");

test("[R-68][R-59] nazwa celu z zaznaczenia; własna nazwa zostaje; „Ułóż z zaznaczenia” wraca", async ({ page }) => {
  await h.zalogujRodzica(page);
  const nazwa = page.locator("#gName");
  await page.selectOption("#gArea", "matematyka");
  await expect(nazwa).toHaveValue("");

  await page.check('#gSets input[value="cz-ustaw"]');
  await expect(nazwa).toHaveValue("Ustaw zegar: godzina i za ile");
  await page.check('#gSets input[value="cz-zegar"]');
  await expect(nazwa).toHaveValue("Zegar: która godzina?, Ustaw zegar: godzina i za ile");

  // cały temat → nazwa tematu; termin dopisuje się na końcu
  for (const z of ["cz-godziny", "cz-uplyw", "cz-kalendarz", "cz-zegary"]) await page.check(`#gSets input[value="${z}"]`);
  await expect(nazwa).toHaveValue("Data i czas");
  await page.fill("#gDue", "2026-12-15");
  await expect(nazwa).toHaveValue("Data i czas (do 15.12)");

  // własna nazwa nie zmienia się przy dalszym zaznaczaniu
  await nazwa.fill("Sprawdzian z zegara");
  await page.uncheck('#gSets input[value="cz-kalendarz"]');
  await expect(nazwa).toHaveValue("Sprawdzian z zegara");
  await page.getByText("Ułóż z zaznaczenia").click();
  // 5 zestawów to za długa nazwa → pierwszy i „+ 4 zestawy”
  await expect(nazwa).toHaveValue("Zegar: która godzina? + 4 zestawy (do 15.12)");

  // puste pole: zostaje puste przy pisaniu, a przy zapisie poszłaby nazwa z zaznaczenia
  // (celu nie zapisujemy — cel z matematyki ustawia zegar.spec.js)
  await nazwa.fill("");
  await expect(nazwa).toHaveValue("");
  await expect(page.locator("#gNameHint")).toContainText("Puste pole = nazwa z zaznaczenia");
});
