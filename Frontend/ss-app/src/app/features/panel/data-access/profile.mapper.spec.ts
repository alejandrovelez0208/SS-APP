import { describe, expect, it } from 'vitest';
import { AccountMapper } from './profile.mapper';
import { ProfileApiResponse } from '@shared/services/profiles/profile-api.service';

describe('AccountMapper.toProfile', () => {
  it('maps ad fields, availability, i18n and photo moderation state', () => {
    const dto = {
      id: 1,
      profileName: 'Real Name',
      adTitle: 'Aviso publico',
      adSlug: 'aviso-publico',
      adStatus: 'ACTIVE',
      adPublishedAt: '2026-12-15T10:00:00Z',
      availableNowUntil: '2026-12-15T12:00:00Z',
      headline: 'Headline',
      headlineEn: 'English headline',
      aboutShort: 'Short',
      aboutShortEn: 'Short EN',
      country: 'Colombia',
      city: 'Medellín',
      zoneSlug: 'el-poblado',
      photos: [
        {
          id: 3,
          url: '/api/images/photo.png',
          isCover: true,
          sortOrder: 0,
          moderationStatus: 'APPROVED',
          visibility: 'PUBLIC',
        },
      ],
    } as unknown as ProfileApiResponse;

    const profile = AccountMapper.toProfile(dto);

    expect(profile.adTitle).toBe('Aviso publico');
    expect(profile.adSlug).toBe('aviso-publico');
    expect(profile.adStatus).toBe('ACTIVE');
    expect(profile.availableNowUntil).toBe('2026-12-15T12:00:00Z');
    expect(profile.headlineEn).toBe('English headline');
    expect(profile.aboutShortEn).toBe('Short EN');
    expect(profile.photos[0].moderationStatus).toBe('APPROVED');
    expect(profile.photos[0].url).toBe('http://localhost:8080/api/images/photo.png');
  });
});
