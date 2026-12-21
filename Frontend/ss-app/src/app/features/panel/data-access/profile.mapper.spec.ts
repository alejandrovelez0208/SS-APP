import { describe, expect, it } from 'vitest';
import { AccountMapper } from './profile.mapper';
import { ProfileApiResponse } from '@shared/services/profiles/profile-api.service';

describe('AccountMapper.toProfile', () => {
  it('maps profile identity, birthDate, physical defaults, contact and photos', () => {
    const dto = {
      id: 1,
      profileName: 'Real Name',
      gender: 'FEMALE',
      age: 27,
      birthDate: '1999-05-10',
      birthDateEstimated: false,
      hairColor: 'Brown',
      heightCm: 170,
      weightKg: 58,
      orientation: 'HETEROSEXUAL',
      country: 'Colombia',
      nationality: 'Argentina',
      phoneCountryCode: '+57',
      phoneNumber: '3000000000',
      website: '',
      channelIds: [1],
      bustCm: 90,
      waistCm: 70,
      hipsCm: 95,
      status: 'ACTIVE',
      verificationStatus: 'VERIFIED',
      complete: true,
      updatedAt: '2026-12-15T10:00:00Z',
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

    expect(profile.profileName).toBe('Real Name');
    expect(profile.country).toBe('Colombia');
    expect(profile.nationality).toBe('Argentina');
    expect(profile.complete).toBe(true);
    expect(profile.birthDate).toBe('1999-05-10');
    expect(profile.age).toBe(27);
    expect(profile.hairColor).toBe('Brown');
    expect(profile.heightCm).toBe(170);
    expect(profile.channelIds).toEqual([1]);
    expect(profile.photos[0].moderationStatus).toBe('APPROVED');
    expect(profile.photos[0].url).toBe('http://localhost:8080/api/images/photo.png');
  });
});
