import AxeBuilder from '@axe-core/playwright';
import { expect, test } from '@playwright/test';
import { json, mockApiFallback, publicProfilePage } from './fixtures/api';

test.describe('Accesibilidad automatizada', () => {
  test('el catálogo público no tiene violaciones críticas', async ({ page }) => {
    await mockApiFallback(page);
    await page.route('**/api/public/profiles?**', (route) => json(route, publicProfilePage));

    await page.goto('/profiles');

    const results = await new AxeBuilder({ page })
      .withTags(['wcag2a', 'wcag2aa'])
      .analyze();

    const critical = results.violations.filter((violation) => violation.impact === 'critical');
    expect(critical).toEqual([]);
  });
});
