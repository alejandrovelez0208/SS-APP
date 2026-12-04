import { PublicProfileSummary } from '../models/public-profile.model';

/**
 * Perfiles de demostración para previsualizar la home mientras no hay
 * suficientes perfiles reales. Solo se usan cuando `environment.demoProfiles`
 * está activo (desarrollo). En producción está desactivado.
 */
export const DEMO_PROFILES: PublicProfileSummary[] = [
  {
    id: 'demo-1',
    profileName: 'Valentina',
    headline: 'Sensual and discreet companion',
    age: 26,
    city: 'Medellín',
    country: 'Colombia',
    coverUrl: '/img/model-1.png',
    basicRate: 250000,
    currency: 'COP',
    verified: true,
    demo: true,
  },
  {
    id: 'demo-2',
    profileName: 'Camila',
    headline: 'Elegant companion for events',
    age: 24,
    city: 'Bogotá',
    country: 'Colombia',
    coverUrl: '/img/model-2.png',
    basicRate: 300000,
    currency: 'COP',
    verified: true,
    demo: true,
  },
  {
    id: 'demo-3',
    profileName: 'Isabella',
    headline: 'Sweet, playful and charming',
    age: 28,
    city: 'Medellín',
    country: 'Colombia',
    coverUrl: '/img/model-3.png',
    basicRate: 350000,
    currency: 'COP',
    verified: true,
    demo: true,
  },
  {
    id: 'demo-4',
    profileName: 'Sofía',
    headline: 'Sophisticated and attentive',
    age: 25,
    city: 'Cali',
    country: 'Colombia',
    coverUrl: '/img/model-4.png',
    basicRate: 280000,
    currency: 'COP',
    verified: true,
    demo: true,
  },
  {
    id: 'demo-5',
    profileName: 'Daniela',
    headline: 'Warm and adventurous',
    age: 23,
    city: 'Cartagena',
    country: 'Colombia',
    coverUrl: '/img/model-5.png',
    basicRate: 320000,
    currency: 'COP',
    verified: true,
    demo: true,
  },
];
