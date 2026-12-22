import { expect, test } from './fixtures/test';
import { json, memberUser, mockApiFallback } from './fixtures/api';

test.describe('AutenticaciÃ³n', () => {
  test('el signup muestra los tipos de perfil y avanza al formulario', async ({
    page,
  }) => {
    await mockApiFallback(page);
    await page.goto('/signup');

    await expect(page.getByRole('heading', { name: 'Tipo de perfil' })).toBeVisible();
    await expect(page.getByText('Independent', { exact: true })).toBeVisible();
    await expect(page.getByText('Studio', { exact: true })).toBeVisible();
    await expect(page.getByText('Member', { exact: true })).toHaveCount(0);

    await page.getByText('Independent', { exact: true }).click();
    await page.getByRole('button', { name: 'SIGUIENTE PASO' }).click();

    await expect(page.getByLabel('Usuario de cuenta')).toBeVisible();
  });

  test('la verificaciÃ³n de email muestra el resultado y enlaza al login', async ({
    page,
  }) => {
    await mockApiFallback(page);
    await page.route('**/api/auth/verify-email**', (route) =>
      json(route, { message: 'Tu correo se verificó correctamente.' }),
    );

    await page.goto('/verify-email?token=e2e-token');

    await expect(
      page.getByText('Tu correo se verificó correctamente.'),
    ).toBeVisible();
    await expect(page.getByRole('link', { name: 'Ir a iniciar sesión' })).toBeVisible();
  });

  test('un token invÃ¡lido muestra el error de verificaciÃ³n', async ({ page }) => {
    await mockApiFallback(page);
    await page.route('**/api/auth/verify-email**', (route) =>
      json(route, { error: 'Este enlace de verificación es inválido o venció.' }, 400),
    );

    await page.goto('/verify-email?token=expired');

    await expect(
      page.getByText('Este enlace de verificación es inválido o venció.'),
    ).toBeVisible();
  });

  test('el login de un miembro redirige al panel', async ({ page }) => {
    await mockApiFallback(page);
    await page.route('**/api/auth/login', (route) => json(route, memberUser));
    await page.addInitScript(() => {
      localStorage.setItem(
        'ss.session.lastActivity',
        String(Date.now() - 2 * 60 * 60 * 1000),
      );
    });

    await page.goto('/login');
    await page.getByLabel('Correo electrónico').fill(memberUser.email);
    await page.getByLabel('Contraseña', { exact: true }).fill('secret123');
    await page.getByRole('button', { name: 'Iniciar sesión' }).click();

    await expect(page).toHaveURL(/\/panel\/overview$/);
  });
});

