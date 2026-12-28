import { expect, test } from './fixtures/test';
import { json, memberUser, mockApiFallback } from './fixtures/api';

const API = 'http://localhost:8080/api';

test.describe('Registro y legales', () => {
  test('no avanza sin aceptar la autorización de datos y la envía al crear la cuenta', async ({
    page,
  }) => {
    await mockApiFallback(page);
    let signupBody: Record<string, unknown> | null = null;
    await page.route(`${API}/auth/signup`, async (route) => {
      signupBody = route.request().postDataJSON() as Record<string, unknown>;
      await json(route, memberUser);
    });

    await page.goto('/signup');
    await page.getByText('Independent', { exact: true }).click();
    await page.getByRole('button', { name: 'SIGUIENTE PASO' }).click();

    await page.getByLabel('Usuario de cuenta').fill('nuevo_usuario');
    await page.getByRole('button', { name: 'SIGUIENTE PASO' }).click();

    await page.getByLabel('Correo electrónico').fill('nuevo@test.com');
    await page.getByLabel('Contraseña', { exact: true }).fill('secret123');
    await page.getByLabel('Confirmar contraseña').fill('secret123');

    const terms = page.getByRole('checkbox');
    await expect(terms).not.toBeChecked();
    const next = page.getByRole('button', { name: 'SIGUIENTE PASO' });
    await expect(next).toBeDisabled();

    await terms.check();
    await expect(next).toBeEnabled();
    await next.click();

    await expect.poll(() => signupBody).not.toBeNull();
    expect(signupBody?.['termsAccepted']).toBe(true);
    await expect(page.getByLabel('Alias público del perfil')).toBeVisible();
  });

  test('muestra términos y privacidad en español con versión y fecha', async ({ page }) => {
    await mockApiFallback(page);
    await page.route('**/api/public/legal/terms', (route) =>
      json(route, {
        slug: 'terms',
        title: 'Términos y condiciones del anunciante',
        body: '## Naturaleza del servicio\n\nSweetScort es un directorio para personas adultas.',
        version: '2026-12-28',
        active: true,
        updatedAt: '2026-12-28T12:00:00Z',
      }),
    );
    await page.route('**/api/public/legal/privacy', (route) =>
      json(route, {
        slug: 'privacy',
        title: 'Política de tratamiento de datos personales',
        body: '## Derechos del titular\n\nEn cumplimiento de la Ley 1581 de 2012 puedes conocer y actualizar tus datos.',
        version: '2026-12-28',
        active: true,
        updatedAt: '2026-12-28T12:00:00Z',
      }),
    );

    await page.goto('/terminos');
    await expect(
      page.getByRole('heading', { name: 'Términos y condiciones del anunciante' }),
    ).toBeVisible();
    await expect(page.getByText('Versión 2026-12-28')).toBeVisible();
    await expect(page.getByText(/Última actualización: 28\/12\/2026/)).toBeVisible();

    await page.goto('/privacidad');
    await expect(
      page.getByRole('heading', { name: 'Política de tratamiento de datos personales' }),
    ).toBeVisible();
    await expect(page.getByText(/Ley 1581 de 2012/)).toBeVisible();
  });
});
