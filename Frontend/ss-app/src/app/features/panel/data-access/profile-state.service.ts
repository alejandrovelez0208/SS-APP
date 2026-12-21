import { Injectable, computed, inject, signal } from '@angular/core';
import { firstValueFrom, catchError, of } from 'rxjs';
import {
  Account,
  AccountType,
  Profile,
  ProfileStatus,
} from '../models/profile.model';
import { computeCompletion } from '../constants/completion-weights';
import { ProfileRepository } from './profile.repository';
import { SubscriptionApiService } from './subscription-api.service';

/**
 * Única fuente de verdad del panel. Los componentes solo leen signals y
 * llaman acciones; nunca hablan con el repositorio directamente.
 */
@Injectable()
export class ProfileStateService {
  private readonly repository = inject(ProfileRepository);
  private readonly subscriptionApi = inject(SubscriptionApiService);

  private readonly accountState = signal<Account | null>(null);
  private readonly planNameState = signal<string | null>(null);
  private readonly analyticsEnabledState = signal(false);
  private readonly selectedProfileId = signal<string | null>(null);
  private readonly selectedAdIdState = signal<number | null>(null);

  private readonly loadingState = signal(false);
  private readonly errorState = signal<string | null>(null);

  readonly loading = this.loadingState.asReadonly();
  readonly error = this.errorState.asReadonly();

  readonly account = this.accountState.asReadonly();
  readonly planName = this.planNameState.asReadonly();
  readonly analyticsEnabled = this.analyticsEnabledState.asReadonly();
  readonly accountType = computed(() => this.accountState()?.type);
  readonly isAgency = computed(() => this.accountType() === AccountType.AGENCY);
  readonly profiles = computed(() => this.accountState()?.profiles ?? []);
  readonly canAddProfile = computed(() => {
    const account = this.accountState();
    return !!account && account.profiles.length < account.maxProfiles;
  });

  readonly selectedAdId = this.selectedAdIdState.asReadonly();

  selectAd(id: number | null): void {
    this.selectedAdIdState.set(id);
  }

  readonly selectedProfile = computed<Profile | null>(() => {
    const account = this.accountState();
    if (!account) {
      return null;
    }
    const id = this.selectedProfileId();
    return (
      account.profiles.find((profile) => profile.id === id) ??
      account.profiles.find((profile) => profile.isPrimary) ??
      account.profiles[0] ??
      null
    );
  });

  readonly completion = computed(() => computeCompletion(this.selectedProfile()));

  async load(): Promise<void> {
    this.loadingState.set(true);
    this.errorState.set(null);

    try {
      const [baseAccount, subscription] = await Promise.all([
        this.repository.getAccount(),
        firstValueFrom(
          this.subscriptionApi.getMySubscription().pipe(catchError(() => of(null))),
        ),
      ]);
      const account = subscription
        ? { ...baseAccount, maxProfiles: subscription.maxProfiles }
        : baseAccount;
      this.planNameState.set(subscription?.planName ?? null);
      this.analyticsEnabledState.set(subscription?.analytics === true);
      this.accountState.set(account);

      const currentId = this.selectedProfileId();
      const primary =
        account.profiles.find((profile) => profile.isPrimary) ?? account.profiles[0];
      const nextSelection =
        currentId && account.profiles.some((profile) => profile.id === currentId)
          ? currentId
          : (primary?.id ?? null);

      this.selectedProfileId.set(nextSelection);
    } catch (error: unknown) {
      console.error('Error loading profile', error);
      this.errorState.set('Could not load your profile. Please try again.');
    } finally {
      this.loadingState.set(false);
    }
  }

  selectProfile(id: string): void {
    this.selectedProfileId.set(id);
  }

  /**
   * Recarga la cuenta conservando el perfil seleccionado. Se usa tras acciones
   * que cambian el estado en el servidor (por ejemplo, revocar consentimiento).
   */
  async reload(): Promise<void> {
    const selected = this.selectedProfileId();
    await this.load();
    if (selected) {
      this.selectedProfileId.set(selected);
    }
  }

  async addProfile(profileName: string): Promise<void> {
    const created = await this.repository.createProfile(profileName);
    this.accountState.update((account) => {
      if (!account) {
        return account;
      }
      return { ...account, profiles: [...account.profiles, created] };
    });
    this.selectedProfileId.set(created.id);
  }

  async updateProfile(patch: Partial<Profile>): Promise<void> {
    const profile = this.selectedProfile();
    if (!profile) {
      return;
    }
    const updated = await this.repository.updateProfile(profile.id, patch);
    this.replaceProfile(updated);
  }

  async setStatus(status: ProfileStatus, profileId?: string): Promise<void> {
    const profile = profileId
      ? this.profiles().find((item) => item.id === profileId)
      : this.selectedProfile();
    if (!profile) {
      return;
    }
    const updated = await this.repository.setStatus(profile.id, status);
    this.replaceProfile(updated, profileId === undefined);
  }

  async addPhoto(file: File): Promise<void> {
    const profile = this.selectedProfile();
    if (!profile) {
      return;
    }
    const updated = await this.repository.addPhoto(profile.id, file);
    this.replaceProfile(updated);
  }

  async removePhoto(photoId: string): Promise<void> {
    const profile = this.selectedProfile();
    if (!profile) {
      return;
    }
    const updated = await this.repository.removePhoto(profile.id, photoId);
    this.replaceProfile(updated);
  }

  async setCover(photoId: string): Promise<void> {
    const profile = this.selectedProfile();
    if (!profile) {
      return;
    }
    const updated = await this.repository.setCover(profile.id, photoId);
    this.replaceProfile(updated);
  }

  private replaceProfile(updated: Profile, select = true): void {
    this.accountState.update((account) => {
      if (!account) {
        return account;
      }
      return {
        ...account,
        profiles: account.profiles.map((profile) =>
          profile.id === updated.id ? updated : profile,
        ),
      };
    });
    if (select) {
      this.selectedProfileId.set(updated.id);
    }
  }
}
