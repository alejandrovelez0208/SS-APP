import { describe, expect, it } from 'vitest';
import { AdDto } from '../data-access/panel-ad-api.service';
import { computeAdCompletion } from './ad-completion';

const baseAd: AdDto = {
  id: 5,
  profileId: 1,
  title: 'Aviso publico',
  slug: 'aviso-publico',
  status: 'DRAFT',
  city: 'Medellín',
  zoneSlug: 'el-poblado',
  summary: 'Resumen',
  description: 'Descripcion larga',
  priceFrom: 250000,
  currency: 'COP',
  availableAllDay: true,
  scheduleFrom: null,
  scheduleTo: null,
  coverPhotoId: 11,
  coverUrl: '/uploads/cover.jpg',
  publishedAt: null,
  moderationReason: null,
  createdAt: '2026-12-15T10:00:00Z',
  updatedAt: '2026-12-15T10:00:00Z',
  photoIds: [11],
  serviceIds: [1],
  modalityIds: [2],
};

describe('computeAdCompletion', () => {
  it('sin anuncio devuelve 0% y todas las secciones pendientes', () => {
    const result = computeAdCompletion(null);
    expect(result.percent).toBe(0);
    expect(result.sections).toHaveLength(9);
    expect(result.sections.every((section) => !section.complete)).toBe(true);
    expect(result.nextStep?.key).toBe('title');
  });

  it('un anuncio completo llega a 100%', () => {
    const result = computeAdCompletion(baseAd);
    expect(result.percent).toBe(100);
    expect(result.nextStep).toBeNull();
  });

  it('sin portada o descripcion la barra baja y señala el siguiente paso', () => {
    const partial = { ...baseAd, coverPhotoId: null, photoIds: [], summary: null };
    const result = computeAdCompletion(partial);
    expect(result.percent).toBe(65);
    expect(result.nextStep?.key).toBe('summary');
    expect(result.sections.find((section) => section.key === 'photos')?.complete).toBe(false);
  });
});
