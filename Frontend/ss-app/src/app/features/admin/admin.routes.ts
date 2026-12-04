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
        path: 'reports',
        loadComponent: () => import('./pages/reports/reports').then((m) => m.AdminReports),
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
