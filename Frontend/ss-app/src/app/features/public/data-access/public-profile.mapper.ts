import { resolveApiUrl } from '@shared/utils/api-url';
import {
  PublicProfileDetail,
  PublicProfileDetailDto,
  PublicProfilePageDto,
  PublicProfilePhoto,
  PublicProfilePhotoDto,
  PublicProfileSummary,
  PublicProfileSummaryDto,
} from '../models/public-profile.model';

export function toPublicProfileSummary(
  dto: PublicProfileSummaryDto,
): PublicProfileSummary {
  return {
    id: String(dto.id),
    profileName: dto.profileName,
    headline: dto.headline ?? '',
    age: dto.age,
    city: dto.city ?? '',
    country: dto.country ?? '',
    coverUrl: resolveApiUrl(dto.coverUrl),
    basicRate: dto.basicRate,
    currency: dto.currency ?? 'COP',
    verified: dto.verified,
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
    slug: dto.slug,
    zoneSlug: dto.zoneSlug,
    verificationLevel: dto.verificationLevel,
    photosVerified: dto.photosVerified,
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
  };
}

function toTime(value: string | null): string {
  return value ? value.slice(0, 5) : '';
}
