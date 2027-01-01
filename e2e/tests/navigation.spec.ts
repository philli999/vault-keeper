import { expect, test } from '@playwright/test';

test.describe('Startseite', () => {

  test('zeigt die Kampagne des Demo-Vaults und führt zu ihrer Notiz', async ({ page }) => {
    await page.goto('/');

    const card = page.locator('.campaigns mat-card', { hasText: 'Die Asche von Dornbach' });
    await expect(card).toBeVisible();
    await expect(card).toContainText('läuft');
    await expect(card.getByRole('button', { name: 'Zum Spieltisch' })).toBeDisabled();

    await card.getByRole('link', { name: 'Übersicht' }).click();
    await expect(page.getByRole('heading', { level: 1, name: 'Die Asche von Dornbach' })).toBeVisible();
  });

  test('listet die Bereiche je Gruppe mit ihrer Zahl', async ({ page }) => {
    await page.goto('/');

    const welt = page.locator('.groups mat-card', { hasText: 'Welt' });
    const npcs = welt.getByRole('link', { name: /NPCs/ });
    await expect(npcs).toHaveAttribute('href', '/bereich/npcs');
    await expect(npcs).toContainText(/\d+/);

    const werkzeuge = page.locator('.groups mat-card', { hasText: 'Werkzeuge' });
    await werkzeuge.getByRole('link', { name: /Alle Notizen/ }).click();
    await expect(page).toHaveURL(/\/notizen$/);
    await expect(page.getByRole('link', { name: 'Dornbach', exact: true })).toBeVisible();
  });
});

test.describe('Leiste', () => {

  test('zeigt die Gruppen und öffnet ein Menü mit ihren Bereichen', async ({ page }) => {
    await page.goto('/');
    const nav = page.getByRole('navigation', { name: 'Bereiche' });

    for (const group of ['Kampagnen', 'Kompendium', 'Welt', 'Bibliothek', 'Werkzeuge']) {
      await expect(nav.getByRole('button', { name: new RegExp(`^${group}`) })).toBeVisible();
    }

    await nav.getByRole('button', { name: /^Welt/ }).click();
    await page.getByRole('menuitem', { name: /NPCs/ }).click();
    await expect(page).toHaveURL(/\/bereich\/npcs$/);
  });

  test('Werkzeuge führen zu den festen Seiten', async ({ page }) => {
    await page.goto('/');

    await page.getByRole('navigation', { name: 'Bereiche' }).getByRole('button', { name: /^Werkzeuge/ }).click();
    await page.getByRole('menuitem', { name: /Warnungen/ }).click();
    await expect(page.getByRole('heading', { level: 1, name: 'Warnungen' })).toBeVisible();
  });

  test('die Marke führt zurück zur Startseite', async ({ page }) => {
    await page.goto('/notizen');

    await page.getByRole('link', { name: 'Vault Keeper' }).click();
    await expect(page).toHaveURL(/\/$/);
    await expect(page.locator('.campaigns')).toBeVisible();
  });
});

test.describe('Leiste auf dem Handy', () => {
  test.use({ viewport: { width: 390, height: 844 } });

  test('zeigt die Gruppen in der Seitenleiste statt oben', async ({ page }) => {
    await page.goto('/');

    await expect(page.getByRole('navigation', { name: 'Bereiche' })).toBeHidden();

    await page.getByRole('button', { name: 'Menü' }).click();
    const sidenav = page.locator('mat-sidenav');
    await expect(sidenav.getByText('Welt', { exact: true })).toBeVisible();

    await sidenav.getByRole('link', { name: /NPCs/ }).click();
    await expect(page).toHaveURL(/\/bereich\/npcs$/);
    await expect(sidenav).toBeHidden();
  });
});

test.describe('Bereichsliste', () => {

  test('zeigt die NPCs als Tabelle und filtert über die Adresse', async ({ page }) => {
    await page.goto('/bereich/npcs');

    await expect(page.getByRole('heading', { level: 1, name: 'NPCs' })).toBeVisible();
    await expect(page.getByRole('columnheader', { name: 'Haltung' })).toBeVisible();
    await expect(page.getByRole('link', { name: 'Elsa Brandt', exact: true })).toBeVisible();

    await page.getByRole('combobox', { name: 'Haltung' }).click();
    await page.getByRole('option', { name: 'feindselig' }).click();
    await expect(page).toHaveURL(/attitude=hostile/);
    await expect(page.getByRole('link', { name: 'Elsa Brandt', exact: true })).toBeHidden();

    await page.reload();
    await expect(page.getByRole('link', { name: 'Elsa Brandt', exact: true })).toBeHidden();
    await expect(page.getByRole('combobox', { name: 'Haltung' })).toContainText('feindselig');
  });

  test('ein Klick zeigt die Vorschau, „Ganze Notiz“ öffnet die Detailseite', async ({ page }) => {
    await page.goto('/bereich/npcs');

    await page.getByRole('link', { name: 'Elsa Brandt', exact: true }).click();
    await expect(page).toHaveURL(/preview=NPCs%2FElsa(%20|\+)Brandt\.md/);
    const preview = page.locator('app-note-preview');
    await expect(preview.getByRole('heading', { name: 'Elsa Brandt' })).toBeVisible();

    await preview.getByRole('link', { name: 'Ganze Notiz' }).click();
    await expect(page.getByRole('heading', { level: 1, name: 'Elsa Brandt' })).toBeVisible();
  });

  test('ein Wikilink in der Vorschau wechselt die Vorschau, Escape schließt sie', async ({ page }) => {
    await page.goto('/bereich/npcs?preview=NPCs%2FElsa%20Brandt.md');
    const preview = page.locator('app-note-preview');
    await expect(preview.getByRole('heading', { name: 'Elsa Brandt' })).toBeVisible();

    await preview.locator('.note-body').getByRole('link', { name: 'Harbin Oster' }).click();
    await expect(preview.getByRole('heading', { name: 'Harbin Oster' })).toBeVisible();
    await expect(page).toHaveURL(/\/bereich\/npcs\?/);

    await page.keyboard.press('Escape');
    await expect(preview).toBeHidden();
  });
});

test.describe('Monster', () => {

  test('sortiert nach Herausforderungsgrad mit Brüchen', async ({ page }) => {
    await page.goto('/bereich/monsters?sort=cr');

    const names = page.locator('td:first-child a');
    await expect(names).toHaveText(['Goblin', 'Aschewolf']);   // HG 1/4 vor HG 1
  });

  test('filtert den Herausforderungsgrad als Bereich', async ({ page }) => {
    await page.goto('/bereich/monsters?cr_min=1');

    await expect(page.getByRole('link', { name: 'Aschewolf', exact: true })).toBeVisible();
    await expect(page.getByRole('link', { name: 'Goblin', exact: true })).toBeHidden();
  });
});
