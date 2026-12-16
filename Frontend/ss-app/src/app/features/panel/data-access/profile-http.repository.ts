import { inject, Injectable } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { AuthSessionService } from '@core/auth/auth-session.service';
import {
  ProfileApiService,
  ProfileUpdatePayload,
} from '@shared/services/profiles/profile-api.service';
import { Account, Profile, ProfileStatus } from '../models/profile.model';
import { AccountMapper } from './profile.mapper';
import { ProfileRepository } from './profile.repository';

@Injectable()
export class ProfileHttpRepository extends ProfileRepository {
  private readonly profileApi = inject(ProfileApiService);
  private readonly auth = inject(AuthSessionService);

  override async getAccount(): Promise<Account> {
    const user = this.auth.getCurrentUser();
    if (!user) {
      throw new Error('No authenticated user');
    }

    const dtos = await firstValueFrom(this.profileApi.getProfiles());
    return AccountMapper.toAccount(dtos, user);
  }

  override async updateProfile(id: string, patch: Partial<Profile>): Promise<Profile> {
    const payload = this.toPayload(patch);
    const dto = await firstValueFrom(this.profileApi.updateProfile(id, payload));
    return AccountMapper.toProfile(dto);
  }

  override async setStatus(id: string, status: ProfileStatus): Promise<Profile> {
    const dto = await firstValueFrom(this.profileApi.updateProfileStatus(id, status));
    return AccountMapper.toProfile(dto);
  }

  override async addPhoto(id: string, file: File): Promise<Profile> {
    const dto = await firstValueFrom(this.profileApi.addProfilePhoto(id, file));
    return AccountMapper.toProfile(dto);
  }

  override async removePhoto(id: string, photoId: string): Promise<Profile> {
    const dto = await firstValueFrom(this.profileApi.removeProfilePhoto(id, photoId));
    return AccountMapper.toProfile(dto);
  }

  override async setCover(id: string, photoId: string): Promise<Profile> {
    const dto = await firstValueFrom(this.profileApi.setProfileCover(id, photoId));
    return AccountMapper.toProfile(dto);
  }

  override async createProfile(profileName: string): Promise<Profile> {
    const dto = await firstValueFrom(this.profileApi.createProfile(profileName));
    return AccountMapper.toProfile(dto);
  }

  private toPayload(patch: Partial<Profile>): ProfileUpdatePayload {
    const payload: ProfileUpdatePayload = {};

    if ('profileName' in patch) payload.profileName = patch.profileName;
    if ('adTitle' in patch) payload.adTitle = patch.adTitle;
    if ('headlineEn' in patch) payload.headlineEn = patch.headlineEn;
    if ('aboutShortEn' in patch) payload.aboutShortEn = patch.aboutShortEn;
    if ('gender' in patch) payload.gender = patch.gender;
    if ('age' in patch) payload.age = patch.age;
    if ('hairColor' in patch) payload.hairColor = patch.hairColor;
    if ('heightCm' in patch) payload.heightCm = patch.heightCm;
    if ('weightKg' in patch) payload.weightKg = patch.weightKg;
    if ('orientation' in patch) payload.orientation = patch.orientation;
    if ('country' in patch) payload.country = patch.country;
    if ('city' in patch) payload.city = patch.city;
    if ('zoneSlug' in patch) payload.zoneSlug = patch.zoneSlug;
    if ('phoneCountryCode' in patch) payload.phoneCountryCode = patch.phoneCountryCode;
    if ('phoneNumber' in patch) payload.phoneNumber = patch.phoneNumber;
    if ('availableAllDay' in patch) payload.availableAllDay = patch.availableAllDay;
    if ('scheduleFrom' in patch) payload.scheduleFrom = patch.scheduleFrom;
    if ('scheduleTo' in patch) payload.scheduleTo = patch.scheduleTo;
    if ('website' in patch) payload.website = patch.website;
    if ('basicRate' in patch) payload.basicRate = patch.basicRate;
    if ('serviceIds' in patch) payload.serviceIds = patch.serviceIds;
    if ('departureIds' in patch) payload.departureIds = patch.departureIds;
    if ('channelIds' in patch) payload.channelIds = patch.channelIds;
    if ('modalityIds' in patch) payload.modalityIds = patch.modalityIds;
    if ('headline' in patch) payload.headline = patch.headline;
    if ('aboutShort' in patch) payload.aboutShort = patch.aboutShort;
    if ('aboutLong' in patch) payload.aboutLong = patch.aboutLong;
    if ('bustCm' in patch) payload.bustCm = patch.bustCm;
    if ('waistCm' in patch) payload.waistCm = patch.waistCm;
    if ('hipsCm' in patch) payload.hipsCm = patch.hipsCm;

    return payload;
  }
}
