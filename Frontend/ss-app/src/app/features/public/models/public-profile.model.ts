export interface PublicProfilePhotoDto {
  id: number;
  url: string;
  isCover: boolean;
  sortOrder: number;
}

export interface PublicProfileSummaryDto {
  id: number;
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
}

export interface PublicProfileDetailDto {
  id: number;
  slug: string | null;
  zoneSlug: string | null;
  verificationLevel: string | null;
  photosVerified: boolean;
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
}

export interface PublicProfileSummary {
  id: string;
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
  demo?: boolean;
}

export interface PublicProfileDetail extends Omit<PublicProfileSummary, 'coverUrl'> {
  aboutShort: string;
  aboutLong: string;
  hairColor: string;
  heightCm: number | null;
  weightKg: number | null;
  orientation: string;
  phoneCountryCode: string;
  phoneNumber: string;
  website: string;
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

export type PublicProfileGender = 'MALE' | 'FEMALE' | 'NON_BINARY' | 'OTHER';

export interface PublicProfileFilters {
  search: string;
  city: string;
  gender: PublicProfileGender | null;
  serviceId: number | null;
  modalityId: number | null;
  zone?: string;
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
}

export interface CatalogOption {
  id: number;
  label: string;
}
