import { expect, test } from '@playwright/test';

test.describe('Notizen', () => {

  test('Liste zeigt Notizen und filtert nach Tag', async ({ page }) => {
    await page.goto('/notizen');
    await expect(page.getByRole('link', { name: 'Dornbach', exact: true })).toBeVisible();

    await page.goto('/notizen?tag=akt-1');
    await expect(page.getByRole('link', { name: 'Alte Mine', exact: true })).toBeVisible();
    await expect(page.getByRole('link', { name: 'Dornbach', exact: true })).toBeHidden();
  });

  test('Wikilink führt zur verlinkten Notiz', async ({ page }) => {
    await page.goto('/notizen');
    await page.getByRole('link', { name: 'Alte Mine', exact: true }).click();
    await expect(page.getByRole('heading', { level: 1, name: 'Alte Mine' })).toBeVisible();

    await page.locator('.note-body').getByRole('link', { name: 'Schlüssel zur Mine' }).click();
    await expect(page.getByRole('heading', { level: 1, name: 'Schlüssel zur Mine' })).toBeVisible();
  });

  test('Tag-Chip einer Notiz filtert die Liste aller Notizen', async ({ page }) => {
    await page.goto('/notes/Orte/Alte Mine');

    await page.getByRole('link', { name: 'akt-1', exact: true }).click();
    await expect(page).toHaveURL(/\/notizen\?tag=akt-1$/);
    await expect(page.getByRole('link', { name: 'Varek der Graue', exact: true })).toBeVisible();
    await expect(page.getByRole('link', { name: 'Dornbach', exact: true })).toBeHidden();
  });

  test('Inhaltsverzeichnis springt zur Überschrift, Bild wird geladen', async ({ page }) => {
    await page.goto('/notes/Orte/Dornbach');

    await page.getByRole('navigation', { name: 'Inhalt' }).getByRole('button', { name: 'Karte' }).click();
    await expect(page).toHaveURL(/#karte$/);
    await expect(page.locator('#karte')).toBeInViewport();

    const image = page.locator('.note-body img');
    await expect(image).toBeVisible();
    expect(await image.evaluate((img: HTMLImageElement) => img.naturalWidth)).toBeGreaterThan(0);
  });

  test('Datum aus der Frontmatter wird deutsch angezeigt', async ({ page }) => {
    await page.goto('/notes/Sessions/Session 01');
    await expect(page.getByText('Gespielt am')).toBeVisible();
    await expect(page.getByText('24. Oktober 2026')).toBeVisible();
  });
});