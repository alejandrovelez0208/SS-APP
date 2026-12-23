import {
  AccountType,
  ProfileStatus,
  VerificationStatus,
} from '@shared/models/profile-status.model';
import type {
  Gender,
  Orientation,
} from '@shared/models/profile-status.model';

export {
  AccountType,
  ProfileStatus,
  VerificationStatus,
} from '@shared/models/profile-status.model';
export type { Gender, Orientation } from '@shared/models/profile-status.model';

export type PhotoModerationStatus = 'PENDING' | 'APPROVED' | 'REJECTED';

export interface ProfilePhoto {
  id: string;
  url: string;
  isCover: boolean;
  sortOrder: number;
  moderationStatus: PhotoModerationStatus;
  rejectionReason: string | null;
}

/**
 * RF-37: "Mi perfil" = datos de la persona. Nada del anuncio vive aqui.
 */
export interface Profile {
  id: string;
  accountId: string;
  isPrimary: boolean;

  profileName: string;
  gender: Gender;
  age: number | null;
  birthDate: string;
  birthDateEstimated?: boolean;
  country: string;
  nationality: string;

  // Datos fisicos por defecto reutilizables por los anuncios
  hairColor: string;
  heightCm: number;
  weightKg: number;
  orientation: Orientation;
  bustCm: number | null;
  waistCm: number | null;
  hipsCm: number | null;

  // Contacto
  phoneCountryCode: string;
  phoneNumber: string;
  website: string;
  contactInstructions: string;
  channelIds: number[];

  photos: ProfilePhoto[];

  status: ProfileStatus;
  verificationStatus: VerificationStatus;
  complete: boolean;
  updatedAt: string;
}

export interface Account {
  id: string;
  type: AccountType;
  userName: string;
  email: string;
  maxProfiles: number;
  verificationStatus: VerificationStatus;
  profiles: Profile[];
}
