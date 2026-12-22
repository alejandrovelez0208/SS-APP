import { readdirSync, readFileSync, statSync } from 'node:fs';
import { join } from 'node:path';

const ROOTS = [
  'src/app/features/public',
  'src/app/features/auth',
  'src/app/features/panel',
  'src/app/shared/components',
  'src/app/features/landing',
];

const EXTRA_FILES = ['src/app/app.html'];

/**
 * Cadenas inglesas conocidas que no deben volver a aparecer como texto fijo
 * en plantillas del sitio público, autenticación y panel.
 */
const BANNED_PHRASES = [
  'Accept and continue',
  'Skip to main content',
  'Search profiles',
  'Publish profile',
  'Sign in',
  'Sign In',
  'Sign out',
  'By continuing',
  'Activate boost',
  'Available credits',
  'Boost history',
  'No boosts yet',
  'Buy credits',
  'Credit pack',
  'Payment proof',
  'Send order',
  'My orders',
  'Loading boosts',
  'Loading more profiles',
  'Loading profiles',
  'No profiles match your filters',
  'No profiles available',
  'Back to top',
  'All services',
  'All modalities',
  'All genders',
  'Clear filters',
  'Profile filters',
  'Search fixtures',
  'Current password',
  'New password',
  'Confirm new password',
  'Update password',
  'Forgot Password',
  'Reset Password',
  'Back to sign in',
  'Email is required',
  'Password is required',
  'Passwords do not match',
  'No photos yet',
  'Profile not found',
  'Loading profile',
  'Loading ad',
  'NEXT STEP',
  'CREATING ACCOUNT',
  'CREATE ACCOUNT',
  'Profile Type',
  'Account Type',
  'Add photos',
  'Remove photo',
  'Set as cover',
  'No incoming transfer requests',
  'Revoke consent',
  'Request transfer',
  'Incoming transfer requests',
  'Loading boosts',
  'Boost history',
  'No boosts yet',
  'Delete account',
  'Change password',
  'Settings',
  'Signed out',
  'Logout',
];

function collectHtml(dir: string): string[] {
  const files: string[] = [];
  for (const entry of readdirSync(dir)) {
    const full = join(dir, entry);
    if (statSync(full).isDirectory()) {
      files.push(...collectHtml(full));
    } else if (entry.endsWith('.html')) {
      files.push(full);
    }
  }
  return files;
}

function stripTranslations(content: string): string {
  return content
    .replace(/tr\(\s*'(?:[^'\\]|\\.)*'\s*,\s*'(?:[^'\\]|\\.)*'\s*\)/g, '')
    .replace(/tr\(\s*`(?:[^`\\]|\\.)*`\s*,\s*`(?:[^`\\]|\\.)*`\s*\)/g, '');
}

describe('Textos en español (HU-07)', () => {
  it('no reintroduce textos fijos en inglés en plantillas públicas y del panel', () => {
    const files = [...ROOTS.flatMap(collectHtml), ...EXTRA_FILES];
    const failures: string[] = [];

    for (const file of files) {
      const content = stripTranslations(readFileSync(file, 'utf8'));
      for (const phrase of BANNED_PHRASES) {
        if (content.includes(phrase)) {
          failures.push(`${file}: "${phrase}"`);
        }
      }
    }

    expect(failures).toEqual([]);
  });
});
