import { defineConfig, devices } from '@playwright/test';

/**
 * Tests end-to-end del flujo crítico.
 *
 * Por defecto la suite arranca el frontend y simula la API con `page.route`,
 * de modo que no depende de correos reales ni de una base de datos.
 * Para ejecutar contra un backend real: E2E_REAL_API=1 y arranca el backend
 * en http://localhost:8080.
 */
export default defineConfig({
  testDir: './e2e',
  fullyParallel: true,
  forbidOnly: !!process.env['CI'],
  retries: process.env['CI'] ? 2 : 0,
  workers: process.env['CI'] ? 1 : undefined,
  reporter: process.env['CI']
    ? [['list'], ['html', { open: 'never' }]]
    : [['list']],
  use: {
    baseURL: 'http://localhost:4200',
    trace: 'retain-on-failure',
    video: 'retain-on-failure',
    screenshot: 'only-on-failure',
  },
  projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'] } }],
  webServer: {
    command: 'npm start -- --port 4200',
    url: 'http://localhost:4200',
    reuseExistingServer: !process.env['CI'],
    timeout: 180_000,
  },
});
