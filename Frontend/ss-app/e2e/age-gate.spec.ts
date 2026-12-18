import { expect, test } from '@playwright/test';
import { json, mockApiFallback, publicProfilePage } from './fixtures/api';

test('la raÃ­z muestra la home detrÃ¡s de la barrera de edad', async ({ page }) => {
  await mockApiFallback(page);
  await page.route('**/api/public/listings?**', (route) => json(route, publicProfilePage));

  await page.goto('/');

  await expect(page.getByRole('dialog', { name: 'Adult content' })).toBeVisible();
  await page.getByRole('button', { name: 'I am 18 or older' }).click();

  await expect(page.getByRole('dialog', { name: 'Adult content' })).toHaveCount(0);
  await expect(page).toHaveURL(/\/medellin\/el-poblado$/);
  await expect(page.getByRole('heading', { name: 'Discover profiles near you' })).toBeVisible();
});

