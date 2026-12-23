import { describe, expect, it } from 'vitest';
import { toPublicProfileDetail, toPublicProfileShowcase } from './public-profile.mapper';
import { PublicProfileDetailDto } from '../models/public-profile.model';

describe('toPublicProfileDetail', () => {
  it('maps trust, availability, i18n, video and verified photo fields', () => {
    const dto: PublicProfileDetailDto = {
      id: 7,
      profileName: 'Aviso publico',
      profileAlias: 'Sofia',
      adTitle: 'Aviso publico',
      coverUrl: '/api/images/cover.png',
      slug: 'aviso-publico',
      zoneSlug: 'el-poblado',
      verificationLevel: 'IDENTITY_VERIFIED',
      photosVerified: true,
      availableNow: true,
      cleanHistory: true,
      headline: 'Headline',
      headlineEn: 'English headline',
      aboutShort: 'Short',
      aboutShortEn: 'Short EN',
      aboutLong: 'Long',
      age: 27,
      city: 'Medellín',
      country: 'Colombia',
      hairColor: 'Brown',
      heightCm: 170,
      weightKg: 58,
      orientation: 'HETEROSEXUAL',
      phoneCountryCode: '+57',
      phoneNumber: '3000000000',
      website: null,
      basicRate: 250000,
      currency: 'COP',
      availableAllDay: true,
      scheduleFrom: '09:00:00',
      scheduleTo: '18:00:00',
      ageVerifiedAt: '2026-12-01T10:00:00Z',
      identityVerifiedAt: '2026-12-02T10:00:00Z',
      photosVerifiedAt: '2026-12-03T10:00:00Z',
      video: { id: 3, url: '/api/videos/v.mp4', durationSeconds: 8 },
      services: ['Dinner'],
      departures: [],
      channels: ['Whatsapp'],
      modalities: ['Own place'],
      photos: [
        { id: 1, url: '/api/images/photo.png', isCover: true, sortOrder: 0, photosVerified: true },
        { id: 2, url: '/api/images/photo2.png', isCover: false, sortOrder: 1, photosVerified: false },
      ],
    };

    const detail = toPublicProfileDetail(dto);

    expect(detail.id).toBe('7');
    expect(detail.profileAlias).toBe('Sofia');
    expect(detail.coverUrl).toBe('http://localhost:8080/api/images/cover.png');
    expect(detail.adTitle).toBe('Aviso publico');
    expect(detail.availableNow).toBe(true);
    expect(detail.cleanHistory).toBe(true);
    expect(detail.headlineEn).toBe('English headline');
    expect(detail.aboutShortEn).toBe('Short EN');
    expect(detail.ageVerifiedAt).toBe('2026-12-01T10:00:00Z');
    expect(detail.identityVerifiedAt).toBe('2026-12-02T10:00:00Z');
    expect(detail.photosVerifiedAt).toBe('2026-12-03T10:00:00Z');
    expect(detail.video).toEqual({
      id: '3',
      url: 'http://localhost:8080/api/videos/v.mp4',
      durationSeconds: 8,
    });
    expect(detail.photos[0].photosVerified).toBe(true);
    expect(detail.photos[1].photosVerified).toBe(false);
  });

  it('maps showcase profile data and safe fields', () => {
    const showcase = toPublicProfileShowcase({
      id: 5,
      profileAlias: 'Sofia',
      age: 27,
      gender: 'FEMALE',
      hairColor: 'Brown',
      heightCm: 170,
      weightKg: 58,
      orientation: 'HETEROSEXUAL',
      bustCm: null,
      waistCm: null,
      hipsCm: null,
      country: 'Colombia',
      nationality: 'Colombiana',
      website: null,
      contactInstructions: 'Solo llamadas',
      channels: ['WhatsApp'],
      verificationLevel: 'IDENTITY_VERIFIED',
      photosVerified: true,
      ageVerifiedAt: null,
      identityVerifiedAt: null,
      photosVerifiedAt: null,
      cleanHistory: true,
      video: null,
      photos: [
        { id: 1, url: '/api/images/1.png', isCover: true, sortOrder: 0, photosVerified: true },
      ],
    });

    expect(showcase.id).toBe('5');
    expect(showcase.profileAlias).toBe('Sofia');
    expect(showcase.contactInstructions).toBe('Solo llamadas');
    expect(showcase.channels).toEqual(['WhatsApp']);
    expect(showcase.photos).toHaveLength(1);
    expect(showcase.photos[0].url).toBe('http://localhost:8080/api/images/1.png');
    expect(showcase.photos[0].photosVerified).toBe(true);
    expect(showcase.video).toBeNull();
  });

  it('uses safe defaults when optional fields are missing', () => {
    const detail = toPublicProfileDetail({
      id: 9,
      slug: null,
      zoneSlug: null,
      verificationLevel: null,
      photosVerified: false,
      profileName: 'Basico',
      headline: null,
      aboutShort: null,
      aboutLong: null,
      age: null,
      city: null,
      country: null,
      hairColor: null,
      heightCm: null,
      weightKg: null,
      orientation: null,
      phoneCountryCode: null,
      phoneNumber: null,
      website: null,
      basicRate: null,
      currency: 'COP',
      availableAllDay: false,
      scheduleFrom: null,
      scheduleTo: null,
      services: [],
      departures: [],
      channels: [],
      modalities: [],
      photos: [],
    });

    expect(detail.availableNow).toBe(false);
    expect(detail.profileAlias).toBe('Basico');
    expect(detail.coverUrl).toBe('');
    expect(detail.cleanHistory).toBe(false);
    expect(detail.headlineEn).toBe('');
    expect(detail.video).toBeNull();
    expect(detail.photos).toEqual([]);
  });
});
