import { Routes } from '@angular/router';
import { adminGuard } from './features/admin/admin-guard';
import { panelGuard } from './features/panel/panel-guard';

export const routes: Routes = [
  {
    path: '',
    pathMatch: 'full',
    redirectTo: 'medellin/el-poblado',
  },
  {
    path: 'welcome',
    loadComponent: () => import('./features/landing/landing').then((m) => m.Landing),
  },
  {
    path: 'terms',
    loadComponent: () => import('./features/legal/legal-page').then((m) => m.LegalPage),
    data: {
      title: 'Terms of Service',
      body:
        'SweetScort is an adults-only directory. By using the platform you confirm that you are at least 18 years old and legally allowed to view adult content. Profiles must be accurate, consensual and compliant with applicable law. The platform may remove content that is illegal, misleading, abusive or violates moderation policies. Paid plans, featured placements and verification are subject to availability and may be updated. This text is a product draft and must be reviewed by legal counsel before production use.',
    },
  },
  {
    path: 'privacy',
    loadComponent: () => import('./features/legal/legal-page').then((m) => m.LegalPage),
    data: {
      title: 'Privacy Policy',
      body:
        'We collect the information needed to create and manage accounts, publish profiles, verify identity and process payments. We do not sell personal data. Sensitive verification documents should be stored only as long as necessary and deleted after review. You may request access, correction or deletion of your data through account settings or support. This text is a product draft and must be reviewed by legal counsel before production use.',
    },
  },
  {
    path: 'como-verificamos',
    loadComponent: () =>
      import('./features/legal/como-verificamos').then((m) => m.ComoVerificamos),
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
