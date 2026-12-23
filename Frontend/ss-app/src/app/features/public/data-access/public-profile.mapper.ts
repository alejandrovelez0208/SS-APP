import { resolveApiUrl } from '@shared/utils/api-url';
import {
  PublicProfileDetail,
  PublicProfileDetailDto,
  PublicProfilePageDto,
  PublicProfilePhoto,
  PublicProfilePhotoDto,
  PublicProfileShowcase,
  PublicProfileShowcaseDto,
  PublicProfileSummary,
  PublicProfileSummaryDto,
} from '../models/public-profile.model';

export function toPublicProfileSummary(
  dto: PublicProfileSummaryDto,
): PublicProfileSummary {
  return {
    id: String(dto.id),
    adId: dto.adId != null ? String(dto.adId) : null,
    profileName: dto.profileName,
    headline: dto.headline ?? '',
    age: dto.age,
    city: dto.city ?? '',
    country: dto.country ?? '',
    coverUrl: resolveApiUrl(dto.coverUrl),
    basicRate: dto.basicRate,
    currency: dto.currency ?? '',
    verified: dto.verified,
    availableNow: dto.availableNow === true,
    featured: dto.featured === true,
    newAd: dto.newAd === true,
    coverPhotosVerified: dto.coverPhotosVerified === true,
    services: dto.services ?? [],
    slug: dto.slug,
    zoneSlug: dto.zoneSlug,
    verificationLevel: dto.verificationLevel,
  };
}

export function toPublicProfileDetail(
  dto: PublicProfileDetailDto,
): PublicProfileDetail {
  return {
    id: String(dto.id),
    adId: dto.adId != null ? String(dto.adId) : null,
    profileAlias: dto.profileAlias || dto.profileName || dto.adTitle || '',
    coverUrl: resolveApiUrl(dto.coverUrl),
    slug: dto.slug,
    zoneSlug: dto.zoneSlug,
    verificationLevel: dto.verificationLevel,
    photosVerified: dto.photosVerified,
    availableNow: dto.availableNow === true,
    cleanHistory: dto.cleanHistory === true,
    headlineEn: dto.headlineEn ?? '',
    aboutShortEn: dto.aboutShortEn ?? '',
    video: dto.video
      ? {
          id: String(dto.video.id),
          url: resolveApiUrl(dto.video.url),
          durationSeconds: dto.video.durationSeconds,
        }
      : null,
    ageVerifiedAt: dto.ageVerifiedAt ?? null,
    identityVerifiedAt: dto.identityVerifiedAt ?? null,
    photosVerifiedAt: dto.photosVerifiedAt ?? null,
    adTitle: dto.adTitle ?? null,
    profileName: dto.profileName,
    headline: dto.headline ?? '',
    aboutShort: dto.aboutShort ?? '',
    aboutLong: dto.aboutLong ?? '',
    age: dto.age,
    city: dto.city ?? '',
    country: dto.country ?? '',
    hairColor: dto.hairColor ?? '',
    heightCm: dto.heightCm,
    weightKg: dto.weightKg,
    orientation: dto.orientation ?? '',
    phoneCountryCode: dto.phoneCountryCode ?? '',
    phoneNumber: dto.phoneNumber ?? '',
    website: dto.website ?? '',
    contactInstructions: dto.contactInstructions ?? '',
    basicRate: dto.basicRate,
    currency: dto.currency,
    verified: true,
    availableAllDay: dto.availableAllDay,
    scheduleFrom: toTime(dto.scheduleFrom),
    scheduleTo: toTime(dto.scheduleTo),
    services: dto.services ?? [],
    departures: dto.departures ?? [],
    channels: dto.channels ?? [],
    modalities: dto.modalities ?? [],
    photos: (dto.photos ?? []).map(toPublicProfilePhoto),
  };
}

export function toPublicProfileShowcase(
  dto: PublicProfileShowcaseDto,
): PublicProfileShowcase {
  return {
    id: String(dto.id),
    profileAlias: dto.profileAlias ?? '',
    age: dto.age,
    gender: dto.gender ?? '',
    hairColor: dto.hairColor ?? '',
    heightCm: dto.heightCm,
    weightKg: dto.weightKg,
    orientation: dto.orientation ?? '',
    bustCm: dto.bustCm,
    waistCm: dto.waistCm,
    hipsCm: dto.hipsCm,
    country: dto.country ?? '',
    nationality: dto.nationality ?? '',
    website: dto.website ?? '',
    contactInstructions: dto.contactInstructions ?? '',
    channels: dto.channels ?? [],
    verificationLevel: dto.verificationLevel ?? null,
    photosVerified: dto.photosVerified === true,
    ageVerifiedAt: dto.ageVerifiedAt ?? null,
    identityVerifiedAt: dto.identityVerifiedAt ?? null,
    photosVerifiedAt: dto.photosVerifiedAt ?? null,
    cleanHistory: dto.cleanHistory === true,
    video: dto.video
      ? {
          id: String(dto.video.id),
          url: resolveApiUrl(dto.video.url),
          durationSeconds: dto.video.durationSeconds,
        }
      : null,
    photos: (dto.photos ?? []).map(toPublicProfilePhoto),
  };
}

export function toPublicProfilePage(
  dto: PublicProfilePageDto,
): {
  content: PublicProfileSummary[];
  totalElements: number;
  totalPages: number;
  page: number;
  size: number;
} {
  return {
    content: dto.content.map(toPublicProfileSummary),
    totalElements: dto.totalElements,
    totalPages: dto.totalPages,
    page: dto.page,
    size: dto.size,
  };
}

function toPublicProfilePhoto(dto: PublicProfilePhotoDto): PublicProfilePhoto {
  return {
    id: String(dto.id),
    url: resolveApiUrl(dto.url),
    isCover: dto.isCover,
    sortOrder: dto.sortOrder,
    photosVerified: dto.photosVerified === true,
  };
}

function toTime(value: string | null): string {
  return value ? value.slice(0, 5) : '';
}
