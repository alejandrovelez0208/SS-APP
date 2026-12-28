import { Routes } from '@angular/router';
import { adminGuard } from './features/admin/admin-guard';
import { panelGuard } from './features/panel/panel-guard';

export const routes: Routes = [
  {
    path: '',
    pathMatch: 'full',
    redirectTo: 'profiles',
  },
  {
    path: 'welcome',
    loadComponent: () => import('./features/landing/landing').then((m) => m.Landing),
  },
  {
    path: 'terms',
    loadComponent: () => import('./features/legal/legal-page').then((m) => m.LegalPage),
    data: { slug: 'terms' },
  },
  {
    path: 'terminos',
    loadComponent: () => import('./features/legal/legal-page').then((m) => m.LegalPage),
    data: { slug: 'terms' },
  },
  {
    path: 'privacy',
    loadComponent: () => import('./features/legal/legal-page').then((m) => m.LegalPage),
    data: { slug: 'privacy' },
  },
  {
    path: 'privacidad',
    loadComponent: () => import('./features/legal/legal-page').then((m) => m.LegalPage),
    data: { slug: 'privacy' },
  },
  {
    path: 'como-verificamos',
    loadComponent: () => import('./features/legal/legal-page').then((m) => m.LegalPage),
    data: { slug: 'como-verificamos' },
  },
  {
    path: 'signup',
    loadComponent: () => import('./features/auth/signup/signup').then((m) => m.Signup),
  },
  {
    path: 'login',
    loadComponent: () => import('./features/auth/login/login').then((m) => m.Login),
  },
  {
    path: 'forgot-password',
    loadComponent: () =>
      import('./features/auth/forgot-password/forgot-password').then(
        (m) => m.ForgotPassword,
      ),
  },
  {
    path: 'reset-password',
    loadComponent: () =>
      import('./features/auth/reset-password/reset-password').then(
        (m) => m.ResetPassword,
      ),
  },
  {
    path: 'verify-email',
    loadComponent: () =>
      import('./features/auth/verify-email/verify-email').then(
        (m) => m.VerifyEmail,
      ),
  },
  {
    path: 'precios',
    loadComponent: () =>
      import('./features/public/pages/pricing/pricing').then((m) => m.Pricing),
  },
  {
    path: 'profiles',
    loadComponent: () =>
      import('./features/public/pages/public-profiles/public-profiles').then(
        (m) => m.PublicProfiles,
      ),
  },
  {
    path: 'perfil/:id',
    loadComponent: () =>
      import(
        './features/public/pages/public-profile-showcase/public-profile-showcase'
      ).then((m) => m.PublicProfileShowcasePage),
  },
  {
    path: 'profiles/:id',
    loadComponent: () =>
      import(
        './features/public/pages/public-profile-detail/public-profile-detail'
      ).then((m) => m.PublicProfileDetailPage),
  },
  {
    path: 'preview/listings/:id',
    canActivate: [panelGuard],
    loadComponent: () =>
      import(
        './features/public/pages/public-profile-detail/public-profile-detail'
      ).then((m) => m.PublicProfileDetailPage),
    data: { preview: true },
  },
  {
    path: 'preview/profiles/:id',
    canActivate: [panelGuard],
    loadComponent: () =>
      import(
        './features/public/pages/public-profile-detail/public-profile-detail'
      ).then((m) => m.PublicProfileDetailPage),
    data: { preview: true },
  },
  {
    path: 'agency',
    pathMatch: 'full',
    redirectTo: 'panel/profiles',
  },
  {
    path: 'panel',
    loadChildren: () => import('./features/panel/panel.routes').then((m) => m.panelRoutes),
  },
  {
    path: 'admin',
    canActivate: [adminGuard],
    loadChildren: () => import('./features/admin/admin.routes').then((m) => m.adminRoutes),
  },
  {
    path: 'access-restricted',
    loadComponent: () =>
      import('./features/admin/pages/access-restricted/access-restricted').then(
        (m) => m.AccessRestricted,
      ),
  },
  {
    path: ':city/:zone',
    loadComponent: () =>
      import('./features/public/pages/public-profiles/public-profiles').then(
        (m) => m.PublicProfiles,
      ),
  },
  {
    path: ':city/:zone/:profileSlug',
    loadComponent: () =>
      import(
        './features/public/pages/public-profile-detail/public-profile-detail'
      ).then((m) => m.PublicProfileDetailPage),
  },
  { path: '**', redirectTo: '', pathMatch: 'full' },
];
