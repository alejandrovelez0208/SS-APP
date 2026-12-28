export interface PublicProfilePhotoDto {
  id: number;
  url: string;
  isCover: boolean;
  sortOrder: number;
  photosVerified?: boolean;
}

export interface PublicProfileSummaryDto {
  id: number;
  adId?: number | null;
  slug: string | null;
  zoneSlug: string | null;
  verificationLevel: string | null;
  profileName: string;
  headline: string | null;
  age: number | null;
  city: string | null;
  country: string | null;
  coverUrl: string | null;
  basicRate: number | null;
  currency: string;
  verified: boolean;
  availableNow?: boolean;
  featured?: boolean;
  newAd?: boolean;
  coverPhotosVerified?: boolean;
  services?: string[];
}

export interface PublicProfileDetailDto {
  id: number;
  adId?: number | null;
  adTitle?: string | null;
  profileAlias?: string | null;
  coverUrl?: string | null;
  coverPhotoId?: number | null;
  slug: string | null;
  zoneSlug: string | null;
  verificationLevel: string | null;
  photosVerified: boolean;
  availableNow?: boolean;
  cleanHistory?: boolean;
  headlineEn?: string | null;
  aboutShortEn?: string | null;
  video?: { id: number; url: string; durationSeconds: number } | null;
  ageVerifiedAt?: string | null;
  identityVerifiedAt?: string | null;
  photosVerifiedAt?: string | null;
  profileName: string;
  headline: string | null;
  aboutShort: string | null;
  aboutLong: string | null;
  age: number | null;
  city: string | null;
  country: string | null;
  hairColor: string | null;
  heightCm: number | null;
  weightKg: number | null;
  orientation: string | null;
  phoneCountryCode: string | null;
  phoneNumber: string | null;
  website: string | null;
  contactInstructions?: string | null;
  basicRate: number | null;
  currency: string;
  availableAllDay: boolean;
  scheduleFrom: string | null;
  scheduleTo: string | null;
  services: string[];
  departures: string[];
  channels: string[];
  modalities: string[];
  photos: PublicProfilePhotoDto[];
}

export interface PublicProfileShowcaseDto {
  id: number;
  profileAlias: string;
  age: number | null;
  gender: string | null;
  hairColor: string | null;
  heightCm: number | null;
  weightKg: number | null;
  orientation: string | null;
  bustCm: number | null;
  waistCm: number | null;
  hipsCm: number | null;
  country: string | null;
  nationality: string | null;
  website: string | null;
  contactInstructions: string | null;
  channels: string[];
  verificationLevel: string | null;
  photosVerified: boolean;
  ageVerifiedAt?: string | null;
  identityVerifiedAt?: string | null;
  photosVerifiedAt?: string | null;
  cleanHistory?: boolean;
  video?: { id: number; url: string; durationSeconds: number } | null;
  photos: PublicProfilePhotoDto[];
}

export interface PublicProfilePageDto {
  content: PublicProfileSummaryDto[];
  totalElements: number;
  totalPages: number;
  page: number;
  size: number;
}

export interface PublicProfilePhoto {
  id: string;
  url: string;
  isCover: boolean;
  sortOrder: number;
  photosVerified: boolean;
}

export interface PublicProfileSummary {
  id: string;
  adId?: string | null;
  slug?: string | null;
  zoneSlug?: string | null;
  verificationLevel?: string | null;
  photosVerified?: boolean;
  profileName: string;
  headline: string;
  age: number | null;
  city: string;
  country: string;
  coverUrl: string;
  basicRate: number | null;
  currency: string;
  verified: boolean;
  availableNow?: boolean;
  featured?: boolean;
  newAd?: boolean;
  coverPhotosVerified?: boolean;
  services?: string[];

}

export interface PublicProfileDetail extends Omit<PublicProfileSummary, 'coverUrl'> {
  adId?: string | null;
  adTitle?: string | null;
  profileAlias: string;
  coverUrl: string;
  cleanHistory: boolean;
  headlineEn: string;
  aboutShortEn: string;
  video: { id: string; url: string; durationSeconds: number } | null;
  ageVerifiedAt?: string | null;
  identityVerifiedAt?: string | null;
  photosVerifiedAt?: string | null;
  aboutShort: string;
  aboutLong: string;
  hairColor: string;
  heightCm: number | null;
  weightKg: number | null;
  orientation: string;
  phoneCountryCode: string;
  phoneNumber: string;
  website: string;
  contactInstructions: string;
  basicRate: number | null;
  currency: string;
  availableAllDay: boolean;
  scheduleFrom: string;
  scheduleTo: string;
  services: string[];
  departures: string[];
  channels: string[];
  modalities: string[];
  photos: PublicProfilePhoto[];
}

export interface PublicProfileShowcase {
  id: string;
  profileAlias: string;
  age: number | null;
  gender: string;
  hairColor: string;
  heightCm: number | null;
  weightKg: number | null;
  orientation: string;
  bustCm: number | null;
  waistCm: number | null;
  hipsCm: number | null;
  country: string;
  nationality: string;
  website: string;
  contactInstructions: string;
  channels: string[];
  verificationLevel: string | null;
  photosVerified: boolean;
  ageVerifiedAt: string | null;
  identityVerifiedAt: string | null;
  photosVerifiedAt: string | null;
  cleanHistory: boolean;
  video: { id: string; url: string; durationSeconds: number } | null;
  photos: PublicProfilePhoto[];
}

export type PublicProfileGender = 'MALE' | 'FEMALE' | 'NON_BINARY' | 'OTHER';

export interface PublicProfileFilters {
  search: string;
  city: string;
  gender: PublicProfileGender | null;
  serviceId: number | null;
  modalityId: number | null;
  zone?: string;
  availableNow?: boolean;
}

export interface ZoneDto {
  id: number;
  slug: string;
  name: string;
  city: string;
  citySlug: string;
  seoTitle: string | null;
  seoDescription: string | null;
  introText: string | null;
  profileCount: number;
  indexable?: boolean;
}

export interface CatalogOption {
  id: number;
  label: string;
}
