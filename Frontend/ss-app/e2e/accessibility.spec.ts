import { expect, test } from './fixtures/test';
import { json, mockApiFallback, publicProfilePage } from './fixtures/api';

test.describe('Accesibilidad y responsive', () => {
  test('el skip link es el primer foco y es visible', async ({ page }) => {
    await mockApiFallback(page);
    await page.route('**/api/public/listings?**', (route) => json(route, publicProfilePage));

    await page.goto('/profiles');
    await page.keyboard.press('Tab');

    const skipLink = page.locator('.skip-link');
    await expect(skipLink).toBeFocused();
    await expect(skipLink).toBeVisible();
  });

  test('el signup se puede completar con teclado', async ({ page }) => {
    await mockApiFallback(page);
    await page.goto('/signup');

    const independentCard = page.getByRole('button', { name: /Independent/ });
    await independentCard.focus();
    await page.keyboard.press('Enter');

    const next = page.getByRole('button', { name: 'SIGUIENTE PASO' });
    await expect(next).toBeEnabled();
    await next.focus();
    await page.keyboard.press('Enter');

    await expect(page.getByLabel('Usuario de cuenta')).toBeVisible();
  });

  test('no hay controles sin nombre accesible en el catÃ¡logo pÃºblico', async ({
    page,
  }) => {
    await mockApiFallback(page);
    await page.route('**/api/public/listings?**', (route) => json(route, publicProfilePage));

    await page.goto('/profiles');

    const unnamed = await page
      .locator('button, a[href], input, select, textarea')
      .evaluateAll((elements) =>
        elements
          .filter((element) => {
            const nativeLabel =
              element instanceof HTMLInputElement ||
              element instanceof HTMLSelectElement ||
              element instanceof HTMLTextAreaElement
                ? Array.from(element.labels ?? [])
                    .map((label) => label.textContent ?? '')
                    .join(' ')
                : '';
            const candidates = [
              element.getAttribute('aria-label'),
              element.getAttribute('aria-labelledby'),
              element.getAttribute('title'),
              nativeLabel,
              element instanceof HTMLInputElement ? element.placeholder : '',
              element.textContent,
            ];
            return !candidates.some((value) => (value ?? '').trim().length > 0);
          })
          .map((element) => element.outerHTML.slice(0, 120)),
      );

    expect(unnamed).toEqual([]);
  });

  test('el catÃ¡logo pÃºblico no desborda a 360px', async ({ page }) => {
    await page.setViewportSize({ width: 360, height: 740 });
    await mockApiFallback(page);
    await page.route('**/api/public/listings?**', (route) => json(route, publicProfilePage));

    await page.goto('/profiles');

    const overflow = await page.evaluate(
      () => document.documentElement.scrollWidth - window.innerWidth,
    );
    expect(overflow).toBeLessThanOrEqual(1);
  });
});


