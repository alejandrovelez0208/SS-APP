import { AccountType } from '../models/profile.model';

export interface PanelNavItem {
  label: string;
  route: string;
  icon: string;
}

const overview: PanelNavItem = { label: 'Resumen', route: 'overview', icon: 'dashboard' };
const settings: PanelNavItem = { label: 'Ajustes', route: 'settings', icon: 'settings' };
const verification: PanelNavItem = {
  label: 'Verification',
  route: 'verification',
  icon: 'verified_user',
};
const boosts: PanelNavItem = { label: 'Boosts', route: 'boosts', icon: 'bolt' };
const analytics: PanelNavItem = { label: 'Analítica', route: 'analytics', icon: 'insights' };
const ad: PanelNavItem = { label: 'Mis anuncios', route: 'anuncios', icon: 'campaign' };

export function navFor(type: AccountType | undefined): PanelNavItem[] {
  if (type === AccountType.AGENCY) {
    return [
      overview,
      analytics,
      ad,
      { label: 'Mis perfiles', route: 'profiles', icon: 'group' },
      verification,
      boosts,
      settings,
    ];
  }

  return [
    overview,
    analytics,
    ad,
    { label: 'Mi perfil', route: 'profiles', icon: 'person' },
    verification,
    boosts,
    settings,
  ];
}
