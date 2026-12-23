import { AuthUser } from '@core/auth/auth.models';
import { resolveApiUrl } from '@shared/utils/api-url';
import { ProfileApiResponse } from '@shared/services/profiles/profile-api.service';
import {
  Account,
  AccountType,
  Gender,
  Orientation,
  PhotoModerationStatus,
  Profile,
  ProfileStatus,
  VerificationStatus,
} from '../models/profile.model';

export class AccountMapper {
  static toAccount(dtos: ProfileApiResponse[], user: AuthUser): Account {
    const profiles = dtos.map((dto, index) => AccountMapper.toProfile(dto, index === 0));

    return {
      id: profiles[0]?.id ?? '',
      type:
        user.accountType === 'AGENCY' ? AccountType.AGENCY : AccountType.INDEPENDENT,
      userName: user.fullName,
      email: user.email,
      // El limite real se carga desde la suscripcion (tabla plan) en ProfileStateService.
      maxProfiles: 0,
      verificationStatus: profiles[0]?.verificationStatus ?? VerificationStatus.PENDING,
      profiles,
    };
  }

  static toProfile(dto: ProfileApiResponse, isPrimary = true): Profile {
    return {
      id: String(dto.id),
      accountId: 'me',
      isPrimary,

      profileName: dto.profileName,
      gender: dto.gender as Gender,
      age: dto.age,
      birthDate: dto.birthDate ?? '',
      birthDateEstimated: dto.birthDateEstimated === true,
      country: dto.country ?? '',
      nationality: dto.nationality ?? '',

      hairColor: dto.hairColor ?? '',
      heightCm: dto.heightCm ?? 0,
      weightKg: dto.weightKg ?? 0,
      orientation: (dto.orientation ?? 'OTHER') as Orientation,
      bustCm: dto.bustCm ?? null,
      waistCm: dto.waistCm ?? null,
      hipsCm: dto.hipsCm ?? null,

      phoneCountryCode: dto.phoneCountryCode ?? '',
      phoneNumber: dto.phoneNumber ?? '',
      website: dto.website ?? '',
      contactInstructions: dto.contactInstructions ?? '',
      channelIds: dto.channelIds ?? [],

      photos: (dto.photos ?? []).map((photo) => ({
        id: String(photo.id),
        url: resolveApiUrl(photo.url),
        isCover: photo.isCover,
        sortOrder: photo.sortOrder,
        moderationStatus: (photo.moderationStatus ?? 'PENDING') as PhotoModerationStatus,
        rejectionReason: photo.rejectionReason ?? null,
      })),

      status: dto.status as ProfileStatus,
      verificationStatus: dto.verificationStatus as VerificationStatus,
      complete: dto.complete === true,
      updatedAt: dto.updatedAt ?? new Date().toISOString(),
    };
  }
}
