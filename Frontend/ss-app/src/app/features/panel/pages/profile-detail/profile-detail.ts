import { HttpErrorResponse } from '@angular/common/http';
import { SlicePipe } from '@angular/common';
import { Component, computed, effect, inject, signal, viewChild } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatSliderModule } from '@angular/material/slider';
import { MatSlideToggleModule } from '@angular/material/slide-toggle';
import { MatTabsModule, type MatTabGroup } from '@angular/material/tabs';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AuthApiService } from '@core/auth/auth-api.service';
import { AuthSessionService } from '@core/auth/auth-session.service';
import { DialogService } from '@shared/services/dialog/dialog.service';
import { NotificationService } from '@shared/services/notification/notification.service';
import { ProfileStatusChip } from '../../components/profile-status-chip/profile-status-chip';
import { ProfileStateService } from '../../data-access/profile-state.service';
import { ProfilePrivacyApiService, ProfileTransfer } from '../../data-access/profile-privacy-api.service';
import { Zone, ZoneApiService } from '@shared/services/zones/zone-api.service';
import {
  ProfileApiService,
  ProfileReadiness,
} from '@shared/services/profiles/profile-api.service';
import {
  Profile,
  ProfileStatus,
  VerificationStatus,
} from '../../models/profile.model';
import { CatalogOptionService } from '@features/panel/data-access/catalog-option-service';
import { AppOptionsService } from '@core/config/app-options.service';
import { SiteConfigService } from '@core/config/site-config.service';
import { StaticDataService } from '@shared/data/static-data.service';

@Component({
  selector: 'app-panel-profile-detail',
  imports: [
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
  private readonly privacyApi = inject(ProfilePrivacyApiService);
  private readonly dialog = inject(DialogService);
  private readonly zoneApi = inject(ZoneApiService);
  private readonly profileApi = inject(ProfileApiService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly appOptions = inject(AppOptionsService);
  private readonly siteConfig = inject(SiteConfigService);
  private readonly staticData = inject(StaticDataService);

  readonly profileTabs = viewChild<MatTabGroup>('profileTabs');
  readonly nationalities = signal<string[]>([]);

  readonly returnTo = signal<string | null>(this.route.snapshot.queryParamMap.get('returnTo'));
  private readonly authApi = inject(AuthApiService);
  private readonly auth = inject(AuthSessionService);

  readonly profile = this.state.selectedProfile;
  readonly isAgency = this.state.isAgency;

  readonly services = this.catalogOptions.services;
  readonly channels = this.catalogOptions.channels;
  readonly departures = this.catalogOptions.departures;
  readonly modalities = this.catalogOptions.modalities;
  readonly cities = this.catalogOptions.cities;
  readonly genders = computed(() =>
    this.appOptions.optionsFor('GENDER').map((option) => ({
      value: option.optionValue as Profile['gender'],
      label: option.label,
    })),
  );
  readonly orientations = computed(() =>
    this.appOptions.optionsFor('ORIENTATION').map((option) => ({
      value: option.optionValue as Profile['orientation'],
      label: option.label,
    })),
  );
  readonly hairColors = computed(() =>
    this.appOptions.optionsFor('HAIR_COLOR').map((option) => option.optionValue),
  );

  readonly defaultCountry = computed(() => this.siteConfig.value('default_country', ''));
  readonly defaultPhoneCode = computed(() => this.siteConfig.value('default_phone_code', ''));

  readonly activeTab = signal(0);
  readonly saving = signal(false);
  readonly profileStatus = ProfileStatus;
  readonly verificationStatus = VerificationStatus;

  readonly transfersIn = signal<ProfileTransfer[]>([]);
  readonly transfersOut = signal<ProfileTransfer[]>([]);
  readonly zones = signal<Zone[]>([]);
  readonly readiness = signal<ProfileReadiness | null>(null);
  readonly transferReason = signal('');
  readonly privacyBusy = signal(false);

  readonly profileTransfers = computed(() => {
    const profile = this.profile();
    if (!profile) {
      return [] as ProfileTransfer[];
    }
    return this.transfersOut().filter((transfer) => String(transfer.profileId) === profile.id);
  });

  readonly photoStats = computed(() => {
    const photos = this.profile()?.photos ?? [];
    return {
      total: photos.length,
      approved: photos.filter((photo) => photo.moderationStatus === 'APPROVED').length,
      pending: photos.filter((photo) => photo.moderationStatus === 'PENDING').length,
      rejected: photos.filter((photo) => photo.moderationStatus === 'REJECTED').length,
    };
  });

  form = new FormGroup({
    profileName: new FormControl('', { nonNullable: true }),
    gender: new FormControl<Profile['gender']>(
      (this.appOptions.optionsFor('GENDER')[0]?.optionValue ?? '') as Profile['gender'],
      { nonNullable: true },
    ),
    birthDate: new FormControl('', { nonNullable: true }),
    hairColor: new FormControl(
      this.appOptions.optionsFor('HAIR_COLOR')[0]?.optionValue ?? '',
      { nonNullable: true },
    ),
    heightCm: new FormControl(168, { nonNullable: true }),
    weightKg: new FormControl(58, { nonNullable: true }),
    orientation: new FormControl<Profile['orientation']>(
      this.siteConfig.value('default_orientation', '') as Profile['orientation'],
      { nonNullable: true },
    ),
    country: new FormControl(this.siteConfig.value('default_country', ''), {
      nonNullable: true,
    }),
    nationality: new FormControl('', { nonNullable: true }),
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
    phoneCountryCode: new FormControl(this.siteConfig.value('default_phone_code', ''), {
      nonNullable: true,
    }),
    phoneNumber: new FormControl('', { nonNullable: true }),
    website: new FormControl('', { nonNullable: true }),
    contactInstructions: new FormControl('', {
      nonNullable: true,
      validators: [Validators.maxLength(300)],
    }),
  });

  private lastBuiltId: string | null = null;

  constructor() {
    this.catalogOptions.load();
    this.zoneApi.getZones().subscribe({
      next: (zones) => this.zones.set(zones),
      error: (error: unknown) => console.error('Error loading zones', error),
    });
    this.staticData.getNationalities().subscribe({
      next: (data) => {
        const names = data
          .map((country) => country.names?.common ?? '')
          .filter((name) => !!name)
          .sort((a, b) => a.localeCompare(b));
        this.nationalities.set(names);
      },
      error: (error: unknown) => console.error('Error loading nationalities', error),
    });

    this.route.paramMap.pipe(takeUntilDestroyed()).subscribe((params) => {
      const id = params.get('id');
      if (id) {
        this.state.selectProfile(id);
      }
    });

    effect(() => {
      const profile = this.profile();
      if (profile && profile.id !== this.lastBuiltId) {
        this.lastBuiltId = profile.id;
        this.writeForm(profile);
      }
    });

    effect(() => {
      const profile = this.profile();
      if (profile) {
        this.loadReadiness(profile.id);
      }
    });

    this.loadTransfers();
  }

  private loadReadiness(profileId: string): void {
    this.profileApi.getReadiness(profileId).subscribe({
      next: (readiness) => this.readiness.set(readiness),
      error: (error: unknown) => console.error('Error loading readiness', error),
    });
  }

  readinessActionLabel(code: string): string | null {
    switch (code) {
      case 'AGE_VERIFIED':
      case 'IDENTITY_VERIFIED':
        return 'Verificar';
      case 'AD_EXISTS':
      case 'TITLE':
      case 'ZONE':
      case 'SUMMARY':
      case 'DESCRIPTION':
      case 'PHOTO_APPROVED':
      case 'PHOTOS':
      case 'PRICE':
      case 'SERVICES':
      case 'MODALITIES':
      case 'SCHEDULE':
        return 'Editar anuncio';
      case 'AD_ACTIVE':
        return 'Publicar anuncio';
      case 'EMAIL':
        return 'Reenviar correo';
      case 'PROFILE_COMPLETE':
        return 'Completar datos';
      case 'MORE_PHOTOS':
      case 'RATE':
      case 'ABOUT':
        return 'Editar anuncio';
      default:
        return null;
    }
  }

  runReadinessAction(code: string): void {
    switch (code) {
      case 'AGE_VERIFIED':
      case 'IDENTITY_VERIFIED':
        void this.router.navigate(['/panel/verification']);
        break;
      case 'AD_EXISTS':
      case 'TITLE':
      case 'ZONE':
      case 'SUMMARY':
      case 'DESCRIPTION':
      case 'PHOTO_APPROVED':
      case 'PHOTOS':
      case 'PRICE':
      case 'SERVICES':
      case 'MODALITIES':
      case 'SCHEDULE':
      case 'MORE_PHOTOS':
      case 'RATE':
      case 'ABOUT': {
        const adId = this.readiness()?.adId;
        void this.router.navigate(
          adId ? ['/panel', 'anuncios', String(adId), 'edit'] : ['/panel', 'anuncios', 'new'],
        );
        break;
      }
      case 'AD_ACTIVE':
        void this.router.navigate(['/panel', 'anuncios']);
        break;
      case 'PROFILE_COMPLETE': {
        const tabs = this.profileTabs();
        if (tabs) {
          tabs.selectedIndex = 0;
        }
        break;
      }
      case 'EMAIL':
        this.resendVerificationEmail();
        break;
      default:
        break;
    }
  }

  private resendVerificationEmail(): void {
    const email = this.auth.getCurrentUser()?.email;
    if (!email) {
      this.notification.error('No se encontró un correo para esta cuenta.');
      return;
    }

    this.authApi.resendVerificationEmail(email).subscribe({
      next: () => {
        this.notification.success('Correo de verificación enviado.');
        this.loadReadiness(this.profile()?.id ?? '');
      },
      error: (error: unknown) => {
        console.error('Error resending verification email', error);
        this.notification.error('No se pudo enviar el correo de verificación.');
      },
    });
  }

  private async activateProfile(): Promise<void> {
    const blockers = this.readiness()?.blockers ?? [];
    if (blockers.includes('AGE_VERIFIED')) {
      this.notification.error('Verifica tu edad antes de publicar tu perfil.');
      void this.router.navigate(['/panel/verification']);
      return;
    }
    try {
      await this.state.setStatus(ProfileStatus.ACTIVE);
      this.auth.refreshCurrentUser();
      this.notification.success('Perfil activado.');
      this.loadReadiness(this.profile()?.id ?? '');
    } catch (error) {
      console.error('Error activating profile', error);
      this.notification.error(
        this.resolveSaveError(error, 'No se pudo activar el perfil.'),
      );
    }
  }

  readinessLabel(code: string): string {
    switch (code) {
      case 'EMAIL':
        return 'Correo verificado';
      case 'AD_EXISTS':
        return 'Crear tu anuncio';
      case 'TITLE':
        return 'Título del anuncio';
      case 'SUMMARY':
        return 'Descripción corta';
      case 'DESCRIPTION':
        return 'Descripción larga';
      case 'PHOTOS':
        return 'Foto de portada';
      case 'PRICE':
        return 'Tarifa';
      case 'SERVICES':
        return 'Servicios';
      case 'MODALITIES':
        return 'Modalidades';
      case 'SCHEDULE':
        return 'Horario';
      case 'PROFILE_COMPLETE':
        return 'Datos del perfil completos';
      case 'AGE_VERIFIED':
        return 'Edad verificada';
      case 'IDENTITY_VERIFIED':
        return 'Identidad verificada';
      case 'ZONE':
        return 'Zona del anuncio';
      case 'PHOTO_APPROVED':
        return 'Foto de portada aprobada';
      case 'AD_ACTIVE':
        return 'Anuncio publicado';
      case 'MORE_PHOTOS':
        return 'Más fotos';
      case 'RATE':
        return 'Tarifa';
      case 'ABOUT':
        return 'Sobre ti';
      default:
        return code;
    }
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
        '¿Revocar consentimiento?',
        'Este perfil se ocultará y necesitará una nueva verificación de identidad antes de poder publicarse de nuevo.',
        'Revocar',
        'Cancelar',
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
            this.notification.success('Consentimiento revocado. El perfil ahora está oculto.');
            await this.state.reload();
          },
          error: (error: unknown) => {
            this.privacyBusy.set(false);
            console.error('Error revoking consent', error);
            this.notification.error('No se pudo revocar el consentimiento.');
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
      this.notification.error('Cuéntanos por qué estás moviendo este perfil.');
      return;
    }

    this.privacyBusy.set(true);
    this.privacyApi.requestTransfer(Number(profile.id), this.transferReason().trim()).subscribe({
      next: () => {
        this.privacyBusy.set(false);
        this.transferReason.set('');
        this.notification.success('Transferencia solicitada. La cuenta actual debe aprobarla.');
        this.loadTransfers();
      },
      error: (error: unknown) => {
        this.privacyBusy.set(false);
        console.error('Error requesting transfer', error);
        this.notification.error('No se pudo solicitar la transferencia.');
      },
    });
  }

  decideTransfer(transfer: ProfileTransfer, approved: boolean): void {
    this.privacyBusy.set(true);
    this.privacyApi.decide(transfer.id, approved).subscribe({
      next: () => {
        this.privacyBusy.set(false);
        this.notification.success(approved ? 'Transferencia aprobada.' : 'Transferencia rechazada.');
        this.loadTransfers();
      },
      error: (error: unknown) => {
        this.privacyBusy.set(false);
        console.error('Error deciding transfer', error);
        this.notification.error('No se pudo actualizar la transferencia.');
      },
    });
  }

  escalateTransfer(transfer: ProfileTransfer): void {
    this.privacyBusy.set(true);
    this.privacyApi.escalate(transfer.id, this.transferReason().trim() || undefined).subscribe({
      next: () => {
        this.privacyBusy.set(false);
        this.notification.success('Transferencia escalada a soporte.');
        this.loadTransfers();
      },
      error: (error: unknown) => {
        this.privacyBusy.set(false);
        console.error('Error escalating transfer', error);
        this.notification.error('No se pudo escalar la transferencia.');
      },
    });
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

  async save(): Promise<void> {
    const profile = this.profile();
    if (!profile) {
      return;
    }

    const value = this.form.getRawValue();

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
      this.notification.error('Las medidas deben estar entre 20 y 300 cm.');
      return;
    }

    this.saving.set(true);
    try {
      await this.state.updateProfile({
        profileName: value.profileName,
        gender: value.gender,
        birthDate: value.birthDate || undefined,
        hairColor: value.hairColor,
        heightCm: value.heightCm,
        weightKg: value.weightKg,
        orientation: value.orientation,
        country: this.defaultCountry() || value.country,
        nationality: value.nationality.trim(),
        bustCm: value.bustCm,
        waistCm: value.waistCm,
        hipsCm: value.hipsCm,
        phoneCountryCode: this.defaultPhoneCode() || value.phoneCountryCode,
        phoneNumber: value.phoneNumber.replace(/\D/g, '').slice(0, 10),
        website: value.website,
        contactInstructions: value.contactInstructions.trim(),
        channelIds: profile.channelIds,
      });

      this.auth.refreshCurrentUser();
      this.profileApi.getReadiness(profile.id).subscribe({
        next: (readiness) => {
          this.readiness.set(readiness);
          this.notification.success(
            readiness.visible
              ? 'Perfil guardado. Tu anuncio está visible.'
              : 'Perfil guardado. Recuerda completar tu anuncio en Mis anuncios para aparecer en el directorio.',
          );
        },
        error: () => this.notification.success('Perfil guardado.'),
      });
    } catch (error) {
      console.error('Error saving profile', error);
      this.notification.error(this.resolveSaveError(error, 'No se pudo guardar el perfil.'));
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
      this.auth.refreshCurrentUser();
      this.notification.success(
        next === ProfileStatus.PAUSED ? 'Perfil pausado.' : 'Perfil reanudado.'
      );
    } catch (error) {
      console.error('Error updating profile status', error);
      this.notification.error('No se pudo actualizar el estado del perfil. Intenta de nuevo.');
    }
  }

  transferStatusLabel(status: string): string {
    switch (status) {
      case 'PENDING':
        return 'Pendiente';
      case 'APPROVED':
        return 'Aprobada';
      case 'REJECTED':
        return 'Rechazada';
      case 'ESCALATED':
        return 'Escalada';
      default:
        return status;
    }
  }

  photoStatusLabel(status: string): string {
    switch (status) {
      case 'APPROVED':
        return 'Publicada';
      case 'REJECTED':
        return 'Rechazada';
      default:
        return 'En revisión';
    }
  }

  onPhoneNumberInput(event: Event): void {
    const input = event.target as HTMLInputElement;
    const digits = input.value.replace(/\D/g, '').slice(0, 10);
    if (input.value !== digits) {
      input.value = digits;
    }
    this.form.controls.phoneNumber.setValue(digits, { emitEvent: false });
    this.form.controls.phoneNumber.markAsDirty();
  }

  uploadVideo(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    const profile = this.profile();
    if (!file || !profile) {
      return;
    }
    this.profileApi.uploadProfileVideo(profile.id, file).subscribe({
      next: () => {
        input.value = '';
        this.notification.success(
          'Video subido. Queda en revisión y se publicará cuando sea aprobado.',
        );
      },
      error: (error: unknown) => {
        input.value = '';
        this.notification.error(
          this.resolveSaveError(error, 'No se pudo subir el video (MP4, máximo 10 segundos y 15 MB).'),
        );
      },
    });
  }

  addPhoto(files: FileList | null): void {
    if (!files?.length) {
      return;
    }
    for (const file of Array.from(files)) {
      void this.state
        .addPhoto(file)
        .then(() => {
          this.notification.success(
            'Foto subida. Se publicará cuando la apruebe moderación.',
          );
        })
        .catch((error: unknown) => {
          console.error('Error uploading photo', error);
          this.notification.error(
            this.resolveSaveError(error, 'No se pudo subir la foto. Intenta de nuevo.'),
          );
        });
    }
  }

  removePhoto(photoId: string): void {
    void this.state.removePhoto(photoId).catch((error) => {
      console.error('Error removing photo', error);
      this.notification.error('No se pudo eliminar la foto. Intenta de nuevo.');
    });
  }

  setCover(photoId: string): void {
    void this.state.setCover(photoId).catch((error) => {
      console.error('Error setting cover photo', error);
      this.notification.error('No se pudo establecer la foto de portada. Intenta de nuevo.');
    });
  }

  private writeForm(profile: Profile): void {
    this.form.patchValue({
      profileName: profile.profileName,
      gender: profile.gender,
      birthDate: profile.birthDate ?? '',
      hairColor: profile.hairColor,
      heightCm: profile.heightCm,
      weightKg: profile.weightKg,
      orientation: profile.orientation,
      country: this.defaultCountry() || profile.country?.trim() || '',
      nationality: profile.nationality ?? '',
      bustCm: profile.bustCm,
      waistCm: profile.waistCm,
      hipsCm: profile.hipsCm,
      phoneCountryCode: this.defaultPhoneCode() || profile.phoneCountryCode?.trim() || '',
      phoneNumber: (profile.phoneNumber ?? '').replace(/\D/g, '').slice(0, 10),
      website: profile.website,
      contactInstructions: profile.contactInstructions ?? '',
    });
  }

  private patchChannels(channelIds: number[]): void {
    void this.state.updateProfile({ channelIds });
  }

  private resolveSaveError(
    error: unknown,
    fallback = 'No se pudo guardar el perfil. Intenta de nuevo.',
  ): string {
    if (error instanceof HttpErrorResponse) {
      const body = error.error;
      if (typeof body === 'string' && body.trim()) {
        return body;
      }
      if (body && typeof body === 'object' && 'error' in body) {
        return String((body as { error: unknown }).error);
      }
    }
    return fallback;
  }
}
