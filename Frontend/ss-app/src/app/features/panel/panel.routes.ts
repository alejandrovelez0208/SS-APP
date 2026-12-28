import { CanDeactivateFn, Routes } from '@angular/router';
import { ProfileHttpRepository } from './data-access/profile-http.repository';
import { ProfileRepository } from './data-access/profile.repository';
import { ProfileStateService } from './data-access/profile-state.service';
import { panelGuard } from './panel-guard';

interface AdEditorLeave {
  confirmLeave?: () => boolean | import('rxjs').Observable<boolean>;
}

const canLeaveAdEditor: CanDeactivateFn<AdEditorLeave> = (component) =>
  component?.confirmLeave ? component.confirmLeave() : true;

export const panelRoutes: Routes = [
  {
    path: '',
    canActivate: [panelGuard],
    providers: [
      { provide: ProfileRepository, useClass: ProfileHttpRepository },
      ProfileStateService,
    ],
    loadComponent: () => import('./layout/panel-shell/panel-shell').then((m) => m.PanelShell),
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'overview' },
      {
        path: 'overview',
        loadComponent: () => import('./pages/overview/overview').then((m) => m.Overview),
      },
      {
        path: 'analytics',
        loadComponent: () => import('./pages/analytics/analytics').then((m) => m.PanelAnalytics),
      },
      {
        path: 'profiles',
        loadComponent: () => import('./pages/profiles/profiles').then((m) => m.Profiles),
      },
      {
        path: 'ad',
        redirectTo: 'anuncios',
        pathMatch: 'full',
      },
      {
        path: 'anuncios',
        loadComponent: () => import('./pages/ads/ads').then((m) => m.PanelAds),
      },
      {
        path: 'anuncios/new',
        canDeactivate: [canLeaveAdEditor],
        loadComponent: () =>
          import('./pages/ad-editor/ad-editor').then((m) => m.PanelAdEditor),
      },
      {
        path: 'anuncios/:id/edit',
        canDeactivate: [canLeaveAdEditor],
        loadComponent: () =>
          import('./pages/ad-editor/ad-editor').then((m) => m.PanelAdEditor),
      },
      {
        path: 'profiles/:id',
        loadComponent: () =>
          import('./pages/profile-detail/profile-detail').then((m) => m.ProfileDetail),
      },
      {
        path: 'settings',
        loadComponent: () => import('./pages/settings/settings').then((m) => m.Settings),
      },
      {
        path: 'verification',
        loadComponent: () =>
          import('./pages/verification/verification').then((m) => m.PanelVerification),
      },
      {
        path: 'boosts',
        loadComponent: () => import('./pages/boosts/boosts').then((m) => m.PanelBoosts),
      },
      {
        path: 'plan',
        loadComponent: () => import('./pages/plan/plan').then((m) => m.PanelPlan),
      },
    ],
  },
];
