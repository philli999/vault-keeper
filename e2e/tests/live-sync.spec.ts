import { expect, test } from '@playwright/test';
import { rmSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';

test.skip(process.platform === 'win32' && !process.env.CI,
  'Docker Desktop meldet Änderungen aus Windows-Ordnern nicht an den Container');

const FILE = join(__dirname, '..', '.vault', 'Sonstiges', 'Live-Test.md');

function writeNote(text: string) {
  writeFileSync(FILE, `# Live-Test\n\n${text}\n`);
}

test('geänderte Notiz wird ohne Neuladen aktualisiert', async ({ page, request }) => {
  writeNote('Erste Fassung');
  try {
    // warten, bis der Watcher die neue Datei eingelesen hat
    await expect.poll(async () => (await request.get('/api/notes')).text(), { timeout: 15_000 })
      .toContain('Live-Test');

    await page.goto('/notes/Sonstiges/Live-Test');
    await expect(page.getByText('Erste Fassung')).toBeVisible();

    writeNote('Zweite Fassung');

    await expect(page.getByText('Zweite Fassung')).toBeVisible({ timeout: 15_000 });
    await expect(page.getByText('Notiz wurde aktualisiert')).toBeVisible();
  } finally {
    rmSync(FILE, { force: true });
  }
});