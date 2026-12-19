import { expect, test as setup } from '@playwright/test';

export const DM_STATE = 'playwright/.auth/dm.json';

setup('als Spielleiter anmelden', async ({ page }) => {
  await page.goto('/login');
  await page.getByLabel('Benutzername').fill('dm');
  await page.getByLabel('Passwort').fill('e2e');
  await page.getByRole('button', { name: 'Anmelden' }).click();
  await expect(page.getByRole('button', { name: 'Abmelden' })).toBeVisible();

  await page.context().storageState({ path: DM_STATE });
});