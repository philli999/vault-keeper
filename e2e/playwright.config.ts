import { defineConfig, devices } from '@playwright/test';

const baseURL = 'http://localhost:8090';

export default defineConfig({
  testDir: './tests',
  fullyParallel: true,
  forbidOnly: !!process.env.CI,
  retries: process.env.CI ? 1 : 0,
  reporter: process.env.CI ? [['html', { open: 'never' }], ['github']] : 'html',

  use: {
    baseURL,
    locale: 'de-DE',
    timezoneId: 'Europe/Berlin',
    trace: 'retain-on-failure',
  },

  projects: [
  { name: 'setup', testMatch: /.*\.setup\.ts/ },
  {
    name: 'chromium',
    use: { ...devices['Desktop Chrome'], storageState: 'playwright/.auth/dm.json' },
    dependencies: ['setup'],
  },
],

  // Startet App und Datenbank aus compose.prod.yaml, gebaut aus dem aktuellen Stand
  webServer: {
    command: 'node prepare-vault.js && docker compose -f ../compose.prod.yaml -p vault-keeper-e2e --env-file .env.e2e up --build',    
	url: `${baseURL}/actuator/health`,
    reuseExistingServer: !process.env.CI,
    timeout: (process.env.CI ? 10 : 5) * 60_000,
    stdout: 'ignore',
    stderr: 'pipe',
  },
});