import { expect, test } from '@playwright/test';

test.describe('Anmeldung', () => {
  test.use({ storageState: { cookies: [], origins: [] } });   // diese Tests starten abgemeldet
  test('Spielleiter meldet sich an und wieder ab', async ({ page }) => {
    await page.goto('/login');

    await page.getByLabel('Benutzername').fill('dm');
    await page.getByLabel('Passwort').fill('e2e');
    await page.getByRole('button', { name: 'Anmelden' }).click();

    const logout = page.getByRole('button', { name: 'Abmelden' });
    await expect(logout).toBeVisible();
    await expect(page).not.toHaveURL(/\/login/);

    await logout.click();
    await expect(logout).toBeHidden();
  });

  test('falsches Passwort zeigt einen Fehler', async ({ page }) => {
    await page.goto('/login');

    await page.getByLabel('Benutzername').fill('dm');
    await page.getByLabel('Passwort').fill('falsch');
    await page.getByRole('button', { name: 'Anmelden' }).click();

    await expect(page.getByRole('alert')).toHaveText('Benutzername oder Passwort falsch.');
    await expect(page).toHaveURL(/\/login/);
  });
});