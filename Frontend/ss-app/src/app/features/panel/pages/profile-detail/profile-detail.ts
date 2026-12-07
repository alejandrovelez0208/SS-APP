import { HttpErrorResponse } from '@angular/common/http';
import { DecimalPipe, SlicePipe } from '@angular/common';
import { Component, computed, effect, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatSliderModule } from '@angular/material/slider';
import { MatSlideToggleModule } from '@angular/material/slide-toggle';
import { MatTabsModule } from '@angular/material/tabs';
import { RouterLink } from '@angular/router';
import { DialogService } from '@shared/services/dialog/dialog.service';
import { NotificationService } from '@shared/services/notification/notification.service';
import { StaticDataService } from '@shared/data/static-data.service';
import { ProfileStatusChip } from '../../components/profile-status-chip/profile-status-chip';
import { ProfileStateService } from '../../data-access/profile-state.service';
import { ProfilePrivacyApiService, ProfileTransfer } from '../../data-access/profile-privacy-api.service';
import {
  Profile,
  ProfileStatus,
  VerificationStatus,
} from '../../models/profile.model';
import { CatalogOptionService } from '@features/panel/data-access/catalog-option-service';
import {
  GENDER_OPTIONS,
  HAIR_COLORS,
  ORIENTATION_OPTIONS,
} from '@features/panel/constants/profile-options';

@Component({
  selector: 'app-panel-profile-detail',
  imports: [
    DecimalPipe,
    MatButtonModule,
    MatCheckboxModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatSelectModule,
    MatSliderModule,
    MatSlideToggleModule,
    MatTabsModule,
    ProfileStatusChip,
    ReactiveFormsModule,
    RouterLink,
    SlicePipe,
  ],
  templateUrl: './profile-detail.html',
  styleUrls: [
    '../../styles/panel-page.css',
    '../../styles/panel-material.css',
    './profile-detail.css',
  ],
})
export class ProfileDetail {
  private readonly state = inject(ProfileStateService);
  private readonly notification = inject(NotificationService);
  private readonly catalogOptions = inject(CatalogOptionService);
  private readonly dataService = inject(StaticDataService);
  private readonly privacyApi = inject(ProfilePrivacyApiService);
  private readonly dialog = inject(DialogService);

  readonly profile = this.state.selectedProfile;
  readonly isAgency = this.state.isAgency;

  readonly services = this.catalogOptions.services;
  readonly channels = this.catalogOptions.channels;
  readonly departures = this.catalogOptions.departures;
  readonly modalities = this.catalogOptions.modalities;
  readonly cities = this.catalogOptions.cities;
  readonly genders = GENDER_OPTIONS;
  readonly orientations = ORIENTATION_OPTIONS;
  readonly hairColors = HAIR_COLORS;

  countries: string[] = [];

  readonly activeTab = signal(0);
  readonly saving = signal(false);
  readonly profileStatus = ProfileStatus;
  readonly verificationStatus = VerificationStatus;

  readonly transfersIn = signal<ProfileTransfer[]>([]);
  readonly transfersOut = signal<ProfileTransfer[]>([]);
  readonly transferReason = signal('');
  readonly privacyBusy = signal(false);

  readonly profileTransfers = computed(() => {
    const profile = this.profile();
    if (!profile) {
      return [] as ProfileTransfer[];
    }
    return this.transfersOut().filter((transfer) => String(transfer.profileId) === profile.id);
  });

  form = new FormGroup({
    profileName: new FormControl('', { nonNullable: true }),
    gender: new FormControl<Profile['gender']>('FEMALE', { nonNullable: true }),
    age: new FormControl(25, { nonNullable: true }),
    hairColor: new FormControl('Brown', { nonNullable: true }),
    heightCm: new FormControl(168, { nonNullable: true }),
    weightKg: new FormControl(58, { nonNullable: true }),
    orientation: new FormControl<Profile['orientation']>('HETEROSEXUAL', {
      nonNullable: true,
    }),
    country: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required],
    }),
    city: new FormControl('Medellín', {
      nonNullable: true,
      validators: [Validators.required],
    }),
    headline: new FormControl('', { nonNullable: true }),
    aboutShort: new FormControl('', { nonNullable: true }),
    aboutLong: new FormControl('', { nonNullable: true }),
    bustCm: new FormControl<number | null>(null, [
      Validators.min(20),
      Validators.max(300),
    ]),
    waistCm: new FormControl<number | null>(null, [
      Validators.min(20),
      Validators.max(300),
    ]),
    hipsCm: new FormControl<number | null>(null, [
      Validators.min(20),
      Validators.max(300),
    ]),
    phoneCountryCode: new FormControl('+57', { nonNullable: true }),
    phoneNumber: new FormControl('', { nonNullable: true }),
    website: new FormControl('', { nonNullable: true }),
    availableAllDay: new FormControl(true, { nonNullable: true }),
    scheduleFrom: new FormControl('09:00', { nonNullable: true }),
    scheduleTo: new FormControl('21:00', { nonNullable: true }),
    basicRate: new FormControl(0, { nonNullable: true }),
  });

  private lastBuiltId: string | null = null;

  constructor() {
    this.catalogOptions.load();
    this.dataService.getNationalities().subscribe({
      next: (data) => {
        const names = data.map((country) => country.names.common).sort((a, b) => a.localeCompare(b));
        this.countries = ['Colombia', ...names.filter((name) => name !== 'Colombia')];

        const selected = this.form.controls.country.value;
        if (selected && !this.countries.includes(selected)) {
          this.form.controls.country.setValue('');
        }
      },
      error: (error) => console.error('Error loading countries', error),
    });

    effect(() => {
      const profile = this.profile();
      if (profile && profile.id !== this.lastBuiltId) {
        this.lastBuiltId = profile.id;
        this.writeForm(profile);
      }
    });

    this.loadTransfers();
  }

  loadTransfers(): void {
    this.privacyApi.incoming().subscribe({
      next: (rows) => this.transfersIn.set(rows),
      error: (error: unknown) => console.error('Error loading incoming transfers', error),
    });
    this.privacyApi.outgoing().subscribe({
      next: (rows) => this.transfersOut.set(rows),
      error: (error: unknown) => console.error('Error loading outgoing transfers', error),
    });
  }

  revokeConsent(): void {
    const profile = this.profile();
    if (!profile || this.privacyBusy()) {
      return;
    }

    this.dialog
      .openConfirmation(
        'Revoke consent?',
        'This profile will be hidden and will need a new identity verification before it can be published again.',
        'Revoke',
        'Cancel',
        'danger',
      )
      .subscribe((confirmed) => {
        if (!confirmed) {
          return;
        }

        this.privacyBusy.set(true);
        this.privacyApi.revokeConsent(Number(profile.id)).subscribe({
          next: async () => {
            this.privacyBusy.set(false);
            this.notification.success('Consent revoked. The profile is now hidden.');
            await this.state.reload();
          },
          error: (error: unknown) => {
            this.privacyBusy.set(false);
            console.error('Error revoking consent', error);
            this.notification.error('Could not revoke consent.');
          },
        });
      });
  }

  requestTransfer(): void {
    const profile = this.profile();
    if (!profile || this.privacyBusy()) {
      return;
    }
    if (!this.transferReason().trim()) {
      this.notification.error('Please tell us why you are moving this profile.');
      return;
    }

    this.privacyBusy.set(true);
    this.privacyApi.requestTransfer(Number(profile.id), this.transferReason().trim()).subscribe({
      next: () => {
        this.privacyBusy.set(false);
        this.transferReason.set('');
        this.notification.success('Transfer requested. The current manager must approve it.');
        this.loadTransfers();
      },
      error: (error: unknown) => {
        this.privacyBusy.set(false);
        console.error('Error requesting transfer', error);
        this.notification.error('Could not request the transfer.');
      },
    });
  }

  decideTransfer(transfer: ProfileTransfer, approved: boolean): void {
    this.privacyBusy.set(true);
    this.privacyApi.decide(transfer.id, approved).subscribe({
      next: () => {
        this.privacyBusy.set(false);
        this.notification.success(approved ? 'Transfer approved.' : 'Transfer rejected.');
        this.loadTransfers();
      },
      error: (error: unknown) => {
        this.privacyBusy.set(false);
        console.error('Error deciding transfer', error);
        this.notification.error('Could not update the transfer.');
      },
    });
  }

  escalateTransfer(transfer: ProfileTransfer): void {
    this.privacyBusy.set(true);
    this.privacyApi.escalate(transfer.id, this.transferReason().trim() || undefined).subscribe({
      next: () => {
        this.privacyBusy.set(false);
        this.notification.success('Transfer escalated to support.');
        this.loadTransfers();
      },
      error: (error: unknown) => {
        this.privacyBusy.set(false);
        console.error('Error escalating transfer', error);
        this.notification.error('Could not escalate the transfer.');
      },
    });
  }

  get availableAllDay(): boolean {
    return this.form.controls.availableAllDay.value;
  }

  selectService(id: number, checked: boolean): void {
    const current = this.profile()?.serviceIds ?? [];
    this.patchServices(
      checked ? [...current, id] : current.filter((value) => value !== id),
    );
  }

  isServiceSelected(id: number): boolean {
    return this.profile()?.serviceIds.includes(id) ?? false;
  }

  selectChannel(id: number, checked: boolean): void {
    const current = this.profile()?.channelIds ?? [];
    this.patchChannels(
      checked ? [...current, id] : current.filter((value) => value !== id),
    );
  }

  isChannelSelected(id: number): boolean {
    return this.profile()?.channelIds.includes(id) ?? false;
  }

  selectModality(id: number, checked: boolean): void {
    const current = this.profile()?.modalityIds ?? [];
    this.patchModalities(
      checked ? [...current, id] : current.filter((value) => value !== id),
    );
  }

  isModalitySelected(id: number): boolean {
    return this.profile()?.modalityIds.includes(id) ?? false;
  }

  selectDeparture(id: number, checked: boolean): void {
    const current = this.profile()?.departureIds ?? [];
    this.patchDepartures(
      checked ? [...current, id] : current.filter((value) => value !== id),
    );
  }

  isDepartureSelected(id: number): boolean {
    return this.profile()?.departureIds.includes(id) ?? false;
  }

  async save(): Promise<void> {
    const profile = this.profile();
    if (!profile) {
      return;
    }

    const value = this.form.getRawValue();
    if (!value.country || !this.countries.includes(value.country)) {
      this.form.controls.country.markAsTouched();
      this.notification.error('Please select a country from the list.');
      return;
    }

    const cityNames = this.cities().map((city) => city.label);
    if (!value.city || (cityNames.length > 0 && !cityNames.includes(value.city))) {
      this.form.controls.city.markAsTouched();
      this.notification.error('Please select a city from the list.');
      return;
    }

    const measurementControls = [
      this.form.controls.bustCm,
      this.form.controls.waistCm,
      this.form.controls.hipsCm,
    ];
    if (
      measurementControls.some(
        (control) => control.hasError('min') || control.hasError('max'),
      )
    ) {
      measurementControls.forEach((control) => control.markAsTouched());
      this.notification.error('Measurements must be between 20 and 300 cm.');
      return;
    }

    this.saving.set(true);
    try {
      await this.state.updateProfile({
        profileName: value.profileName,
        gender: value.gender,
        age: value.age,
        hairColor: value.hairColor,
        heightCm: value.heightCm,
        weightKg: value.weightKg,
        orientation: value.orientation,
        country: value.country,
        city: value.city,
        headline: value.headline,
        aboutShort: value.aboutShort,
        aboutLong: value.aboutLong,
        bustCm: value.bustCm,
        waistCm: value.waistCm,
        hipsCm: value.hipsCm,
        phoneCountryCode: value.phoneCountryCode,
        phoneNumber: value.phoneNumber,
        website: value.website,
        availableAllDay: value.availableAllDay,
        scheduleFrom: value.scheduleFrom,
        scheduleTo: value.scheduleTo,
        basicRate: value.basicRate,
        serviceIds: profile.serviceIds,
        channelIds: profile.channelIds,
        departureIds: profile.departureIds,
        modalityIds: profile.modalityIds,
      });
      this.notification.success('Profile saved.');
    } catch (error) {
      console.error('Error saving profile', error);
      this.notification.error(this.resolveSaveError(error));
    } finally {
      this.saving.set(false);
    }
  }

  async togglePause(): Promise<void> {
    const profile = this.profile();
    if (!profile) {
      return;
    }

    const next =
      profile.status === ProfileStatus.PAUSED
        ? ProfileStatus.ACTIVE
        : ProfileStatus.PAUSED;

    try {
      await this.state.setStatus(next);
      this.notification.success(
        next === ProfileStatus.PAUSED ? 'Profile paused.' : 'Profile resumed.'
      );
    } catch (error) {
      console.error('Error updating profile status', error);
      this.notification.error('Could not update profile status. Please try again.');
    }
  }

  addPhoto(files: FileList | null): void {
    if (!files?.length) {
      return;
    }
    for (const file of Array.from(files)) {
      void this.state.addPhoto(file).catch((error) => {
        console.error('Error uploading photo', error);
        this.notification.error('Could not upload the photo. Please try again.');
      });
    }
  }

  removePhoto(photoId: string): void {
    void this.state.removePhoto(photoId).catch((error) => {
      console.error('Error removing photo', error);
      this.notification.error('Could not remove the photo. Please try again.');
    });
  }

  setCover(photoId: string): void {
    void this.state.setCover(photoId).catch((error) => {
      console.error('Error setting cover photo', error);
      this.notification.error('Could not set the cover photo. Please try again.');
    });
  }

  private writeForm(profile: Profile): void {
    const country = profile.country?.trim() ?? '';
    const validCountry =
      this.countries.length === 0 || this.countries.includes(country) ? country : '';

    this.form.patchValue({
      profileName: profile.profileName,
      gender: profile.gender,
      age: profile.age,
      hairColor: profile.hairColor,
      heightCm: profile.heightCm,
      weightKg: profile.weightKg,
      orientation: profile.orientation,
      country: validCountry,
      city: profile.city?.trim() || 'Medellín',
      headline: profile.headline,
      aboutShort: profile.aboutShort,
      aboutLong: profile.aboutLong,
      bustCm: profile.bustCm,
      waistCm: profile.waistCm,
      hipsCm: profile.hipsCm,
      phoneCountryCode: profile.phoneCountryCode,
      phoneNumber: profile.phoneNumber,
      website: profile.website,
      availableAllDay: profile.availableAllDay,
      scheduleFrom: profile.scheduleFrom,
      scheduleTo: profile.scheduleTo,
      basicRate: profile.basicRate,
    });
  }

  private patchServices(serviceIds: number[]): void {
    void this.state.updateProfile({ serviceIds });
  }

  private patchChannels(channelIds: number[]): void {
    void this.state.updateProfile({ channelIds });
  }

  private patchDepartures(departureIds: number[]): void {
    void this.state.updateProfile({ departureIds });
  }

  private patchModalities(modalityIds: number[]): void {
    void this.state.updateProfile({ modalityIds });
  }

  private resolveSaveError(error: unknown): string {
    if (error instanceof HttpErrorResponse) {
      const body = error.error;
      if (typeof body === 'string' && body.trim()) {
        return body;
      }
      if (body && typeof body === 'object' && 'error' in body) {
        return String((body as { error: unknown }).error);
      }
    }
    return 'Could not save the profile. Please try again.';
  }
}
