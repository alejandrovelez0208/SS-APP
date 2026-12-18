import AxeBuilder from '@axe-core/playwright';
import { expect, test } from './fixtures/test';
import { json, mockApiFallback, publicProfilePage } from './fixtures/api';

test.describe('Accesibilidad automatizada', () => {
  test('el catÃ¡logo pÃºblico no tiene violaciones crÃ­ticas', async ({ page }) => {
    await mockApiFallback(page);
    await page.route('**/api/public/listings?**', (route) => json(route, publicProfilePage));

    await page.goto('/profiles');

    const results = await new AxeBuilder({ page })
      .withTags(['wcag2a', 'wcag2aa'])
      .analyze();

    const critical = results.violations.filter((violation) => violation.impact === 'critical');
    expect(critical).toEqual([]);
  });
});


