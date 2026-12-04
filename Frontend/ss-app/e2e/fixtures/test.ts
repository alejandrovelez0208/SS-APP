import { test as base, expect } from '@playwright/test';

/**
 * Extiende Playwright para saltar la barrera de edad en tests,
 * que ya tiene su propia cobertura de UX.
 */
export const test = base.extend({
  page: async ({ page }, use) => {
    await page.addInitScript(() => {
      localStorage.setItem('ss.ageConfirmed', 'true');
    });
    await use(page);
  },
});

export { expect };
