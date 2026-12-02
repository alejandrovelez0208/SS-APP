import { AuthUser } from '@core/auth/auth.models';
import { environment } from 'environments/environment';
import { ProfileApiResponse } from '@shared/services/profiles/profile-api.service';
import {
  Account,
  AccountType,
  Gender,
  Orientation,
  Profile,
  ProfileStatus,
  VerificationStatus,
} from '../models/profile.model';

export class AccountMapper {
  static toAccount(dto: ProfileApiResponse, user: AuthUser): Account {
    return {
      id: String(dto.id),
      type:
        user.accountType === 'AGENCY' ? AccountType.AGENCY : AccountType.INDEPENDENT,
      userName: user.fullName,
      email: user.email,
      maxProfiles: user.accountType === 'AGENCY' ? 10 : 1,
      verificationStatus: dto.verificationStatus as VerificationStatus,
      profiles: [AccountMapper.toProfile(dto)],
    };
  }

  static toProfile(dto: ProfileApiResponse): Profile {
    return {
      id: String(dto.id),
      accountId: 'me',
      isPrimary: true,

      // Identity
      profileName: dto.profileName,
      gender: dto.gender as Gender,
      age: dto.age,
      country: dto.country ?? '',
      city: dto.city ?? '',
      hairColor: dto.hairColor ?? '',

      // Physical
      heightCm: dto.heightCm ?? 0,
      weightKg: dto.weightKg ?? 0,
      orientation: (dto.orientation ?? 'OTHER') as Orientation,

      // Recommended (no existen aún en el backend)
      headline: dto.headline ?? '',
      aboutShort: dto.aboutShort ?? '',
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
        url: this.toPhotoUrl(photo.url),
        isCover: photo.isCover,
        sortOrder: photo.sortOrder,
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

  private static toPhotoUrl(url: string): string {
    if (!url || url.startsWith('http://') || url.startsWith('https://')) {
      return url;
    }
    const baseUrl = environment.apiUrl.replace(/\/api\/$/, '');
    return `${baseUrl}${url.startsWith('/') ? '' : '/'}${url}`;
  }
}
