import { Routes } from '@angular/router';

export const adminRoutes: Routes = [
  {
    path: '',
    loadComponent: () => import('./layout/admin-shell/admin-shell').then((m) => m.AdminShell),
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'overview' },
      {
        path: 'overview',
        loadComponent: () => import('./pages/overview/overview').then((m) => m.Overview),
      },
      {
        path: 'today',
        loadComponent: () => import('./pages/today/today').then((m) => m.AdminToday),
      },
      {
        path: 'funnel',
        loadComponent: () => import('./pages/funnel/funnel').then((m) => m.AdminFunnel),
      },
      {
        path: 'takedowns',
        loadComponent: () => import('./pages/takedowns/takedowns').then((m) => m.AdminTakedowns),
      },
      {
        path: 'accounts',
        loadComponent: () => import('./pages/accounts/accounts').then((m) => m.Accounts),
      },
      {
        path: 'accounts/:id',
        loadComponent: () =>
          import('./pages/account-detail/account-detail').then((m) => m.AccountDetailPage),
      },
      {
        path: 'profiles',
        loadComponent: () => import('./pages/profiles/profiles').then((m) => m.AdminProfiles),
      },
      {
        path: 'profiles/:id',
        loadComponent: () =>
          import('./pages/profile-detail/profile-detail').then((m) => m.AdminProfileDetail),
      },
      {
        path: 'photos',
        loadComponent: () =>
          import('./pages/photo-moderation/photo-moderation').then(
            (m) => m.AdminPhotoModerationPage,
          ),
      },
      {
        path: 'listings',
        loadComponent: () =>
          import('./pages/listings/listings').then((m) => m.AdminListings),
      },
      {
        path: 'verifications',
        loadComponent: () =>
          import('./pages/verifications/verifications').then((m) => m.AdminVerifications),
      },
      {
        path: 'transfers',
        loadComponent: () => import('./pages/transfers/transfers').then((m) => m.AdminTransfers),
      },
      {
        path: 'reports',
        loadComponent: () => import('./pages/reports/reports').then((m) => m.AdminReports),
      },
      {
        path: 'payments',
        loadComponent: () => import('./pages/payments/payments').then((m) => m.AdminPayments),
      },
      {
        path: 'settings',
        loadComponent: () => import('./pages/settings/settings').then((m) => m.AdminSettings),
      },
      {
        path: 'content',
        loadComponent: () => import('./pages/content/content').then((m) => m.AdminContent),
      },
      {
        path: 'zones',
        loadComponent: () => import('./pages/zones/zones').then((m) => m.AdminZones),
      },
      {
        path: 'audit',
        loadComponent: () => import('./pages/audit/audit').then((m) => m.AdminAudit),
      },
      {
        path: 'user-control',
        loadComponent: () => import('./pages/user-control/user-control').then((m) => m.UserControl),
      },
      {
        path: 'catalogs',
        loadComponent: () => import('./pages/catalogs/catalogs').then((m) => m.Catalogs),
      },
    ],
  },
];
