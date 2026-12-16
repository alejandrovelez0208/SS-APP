import {
  AccountState,
  ApiGender,
  ApiOrientation,
  ModerationState,
  PhotoVisibility,
  ProfileAccountType,
  ProfileState,
  ProfileVerification,
} from './admin-profile.types';

/**
 * Contrato de la API admin de perfiles.
 */
export interface AdminProfilePhotoDto {
  id: number;
  url: string;
  primaryPhoto: boolean;
  sortOrder: number;
  visibility: PhotoVisibility;
  moderationStatus: ModerationState;
}

export interface AdminProfileSummaryDto {
  id: number;
  profileName: string;
  headline: string | null;
  accountId: number;
  accountName: string;
  accountEmail: string | null;
  accountType: ProfileAccountType | null;
  accountEnabled: boolean;
  accountStatus: AccountState;
  gender: ApiGender | null;
  age: number | null;
  city: string | null;
  country: string | null;
  status: ProfileState;
  verificationStatus: ProfileVerification;
  photosCount: number;
  completion: number;
  complete: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface AdminProfileDetailDto extends AdminProfileSummaryDto {
  hairColor: string | null;
  heightCm: number | null;
  weightKg: number | null;
  orientation: ApiOrientation | null;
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
  photos: AdminProfilePhotoDto[];
}

export interface AdminProfileOverviewDto {
  total: number;
  active: number;
  paused: number;
  inactive: number;
  draft: number;
}

export interface AdminProfilePageDto {
  content: AdminProfileSummaryDto[];
  totalElements: number;
  totalPages: number;
  page: number;
  size: number;
  overview: AdminProfileOverviewDto;
}

export interface AdminProfileStatusAuditDto {
  id: number;
  changedBy: string;
  previousStatus: ProfileState;
  newStatus: ProfileState;
  reason: string | null;
  changedAt: string;
}

export interface AdminProfileVerificationAuditDto {
  id: number;
  changedBy: string;
  previousStatus: ProfileVerification;
  newStatus: ProfileVerification;
  reason: string | null;
  changedAt: string;
}

export interface AdminPhotoModerationDto {
  id: number;
  profileId: number;
  profileName: string;
  url: string;
  moderationStatus: ModerationState;
  rejectionReason: string | null;
  createdAt: string;
}

export interface AdminVideoModerationDto {
  id: number;
  profileId: number;
  profileName: string;
  url: string;
  moderationStatus: ModerationState;
  rejectionReason: string | null;
  durationSeconds: number;
  sizeBytes: number;
  createdAt: string;
}

export interface AdminProfileBulkFailureDto {
  id: number;
  reason: string;
}

export interface AdminProfileBulkResultDto {
  succeeded: number[];
  failed: AdminProfileBulkFailureDto[];
}
