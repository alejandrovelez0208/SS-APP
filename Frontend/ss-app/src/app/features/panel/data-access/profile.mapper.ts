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
      maxProfiles: user.accountType === 'AGENCY' ? 10 : 1,
      verificationStatus: profiles[0]?.verificationStatus ?? VerificationStatus.PENDING,
      profiles,
    };
  }

  static toProfile(dto: ProfileApiResponse, isPrimary = true): Profile {
    return {
      id: String(dto.id),
      accountId: 'me',
      isPrimary,

      // Identity
      profileName: dto.profileName,
      adTitle: dto.adTitle ?? dto.headline ?? dto.profileName,
      adSlug: dto.adSlug ?? '',
      adStatus: (dto.adStatus as Profile['adStatus']) ?? 'DRAFT',
      adPublishedAt: dto.adPublishedAt ?? null,
      availableNowUntil: dto.availableNowUntil ?? null,
      gender: dto.gender as Gender,
      age: dto.age,
      country: dto.country ?? '',
      city: dto.city ?? '',
      zoneSlug: dto.zoneSlug ?? '',
      hairColor: dto.hairColor ?? '',

      // Physical
      heightCm: dto.heightCm ?? 0,
      weightKg: dto.weightKg ?? 0,
      orientation: (dto.orientation ?? 'OTHER') as Orientation,

      // Recommended (no existen aún en el backend)
      headline: dto.headline ?? '',
      headlineEn: dto.headlineEn ?? '',
      aboutShort: dto.aboutShort ?? '',
      aboutShortEn: dto.aboutShortEn ?? '',
      aboutLong: dto.aboutLong ?? '',
      bustCm: dto.bustCm ?? null,
      waistCm: dto.waistCm ?? null,
      hipsCm: dto.hipsCm ?? null,

      // Operations
      phoneCountryCode: dto.phoneCountryCode ?? '',
      phoneNumber: dto.phoneNumber ?? '',
      channelIds: dto.channelIds ?? [],
      modalityIds: dto.modalityIds ?? [],
      website: dto.website ?? '',
      serviceIds: dto.serviceIds ?? [],
      departureIds: dto.departureIds ?? [],
      basicRate: dto.basicRate ?? 0,
      currency: 'COP',
      availableAllDay: dto.availableAllDay,
      scheduleFrom: this.toTime(dto.scheduleFrom),
      scheduleTo: this.toTime(dto.scheduleTo),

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
      updatedAt: dto.updatedAt ?? new Date().toISOString(),
    };
  }

  /**
   * El backend serializa LocalTime como "HH:mm:ss"; los inputs usan "HH:mm".
   */
  private static toTime(value: string | null): string {
    return value ? value.slice(0, 5) : '00:00';
  }
}
