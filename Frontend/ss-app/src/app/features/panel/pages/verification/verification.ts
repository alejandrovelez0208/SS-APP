import { DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { RouterLink } from '@angular/router';
import { NotificationService } from '@shared/services/notification/notification.service';
import { AppOptionsService } from '@core/config/app-options.service';
import { SiteConfigService } from '@core/config/site-config.service';
import { ProfileStateService } from '../../data-access/profile-state.service';
import {
  VerificationApiService,
  VerificationDocumentType,
  VerificationOverview,
  VerificationRequest,
  VerificationUpload,
} from '../../data-access/verification-api.service';

@Component({
  selector: 'app-panel-verification',
  imports: [
    DatePipe,
    MatButtonModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatSelectModule,
    RouterLink,
  ],
  templateUrl: './verification.html',
  styleUrls: [
    '../../styles/panel-page.css',
    '../../styles/panel-material.css',
    './verification.css',
  ],
})
export class PanelVerification implements OnInit {
  private readonly api = inject(VerificationApiService);
  private readonly state = inject(ProfileStateService);
  private readonly notification = inject(NotificationService);
  readonly siteConfig = inject(SiteConfigService);
  private readonly appOptions = inject(AppOptionsService);

  readonly overview = signal<VerificationOverview | null>(null);
  readonly loading = signal(false);
  readonly submitting = signal(false);
  readonly error = signal<string | null>(null);

  readonly target = signal<'ACCOUNT' | number>('ACCOUNT');
  readonly documentType = signal<VerificationDocumentType>('CEDULA_CIUDADANIA');
  readonly birthDate = signal('');
  readonly documentFront = signal<File | null>(null);
  readonly documentBack = signal<File | null>(null);
  readonly selfie = signal<File | null>(null);
  readonly diditBusy = signal(false);
  readonly refreshingId = signal<number | null>(null);
  readonly ageFile = signal<File | null>(null);
  readonly ageChecking = signal(false);
  readonly ageResult = signal<string | null>(null);
  readonly trustAccepted = signal(false);
  readonly appealBusy = signal<number | null>(null);

  readonly documentTypes = computed<Array<{ value: VerificationDocumentType; label: string }>>(() =>
    this.appOptions.optionsFor('DOCUMENT_TYPE').map((option) => ({
      value: option.optionValue as VerificationDocumentType,
      label: option.label,
    })),
  );

  readonly profiles = this.state.profiles;
  readonly isAgency = this.state.isAgency;

  ngOnInit(): void {
    void this.state.load();
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.error.set(null);

    this.api.getOverview().subscribe({
      next: (overview) => {
        this.overview.set(overview);
        this.loading.set(false);
      },
      error: (error: unknown) => {
        console.error('Error loading verification', error);
        this.error.set('Could not load your verification status.');
        this.loading.set(false);
      },
    });
  }

  setTarget(value: string): void {
    this.target.set(value === 'ACCOUNT' ? 'ACCOUNT' : Number(value));
  }

  onFile(kind: 'front' | 'back' | 'selfie', event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0] ?? null;

    if (kind === 'front') this.documentFront.set(file);
    if (kind === 'back') this.documentBack.set(file);
    if (kind === 'selfie') this.selfie.set(file);
  }

  onAgeFile(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.ageFile.set(input.files?.[0] ?? null);
    this.ageResult.set(null);
  }

  checkAge(): void {
    const file = this.ageFile();
    if (!file || this.ageChecking()) {
      this.notification.error('Select a selfie first.');
      return;
    }

    const target = this.target();
    this.ageChecking.set(true);
    this.api.checkAge(file, target === 'ACCOUNT' ? undefined : target).subscribe({
      next: (result) => {
        this.ageChecking.set(false);
        this.ageResult.set(result.result);
        this.notification.success(
          result.result === 'PASS'
            ? 'Age verified. You can publish.'
            : 'We need a document check. Continue with Didit.',
        );
        if (result.result === 'PASS') {
          void this.state.load();
        }
      },
      error: (error: unknown) => {
        this.ageChecking.set(false);
        console.error('Error checking age', error);
        this.notification.error(this.errorMessage(error, 'Could not check the age.'));
      },
    });
  }

  startDidit(): void {
    if (this.diditBusy()) {
      return;
    }

    this.diditBusy.set(true);
    const target = this.target();

    this.api.createDiditSession(target === 'ACCOUNT' ? undefined : target).subscribe({
      next: (session) => {
        this.diditBusy.set(false);
        window.location.href = session.url;
      },
      error: (error: unknown) => {
        this.diditBusy.set(false);
        console.error('Error starting Didit session', error);
        this.notification.error(
          this.errorMessage(
            error,
            'Could not start the automatic verification. Try the manual form.',
          ),
        );
      },
    });
  }

  refreshRequest(request: VerificationRequest): void {
    if (this.refreshingId() !== null) {
      return;
    }

    this.refreshingId.set(request.id);
    this.api.refreshDidit(request.id).subscribe({
      next: (updated) => {
        this.refreshingId.set(null);
        this.notification.success(`Status: ${updated.status}`);
        this.load();
        if (updated.status !== 'PENDING') {
          void this.state.load();
        }
      },
      error: (error: unknown) => {
        this.refreshingId.set(null);
        console.error('Error refreshing Didit status', error);
        this.notification.error(
          this.errorMessage(error, 'The provider has no result yet. Try again in a few minutes.'),
        );
      },
    });
  }

  submit(): void {
    if (this.submitting()) {
      return;
    }

    const front = this.documentFront();
    const selfie = this.selfie();

    if (!front || !selfie) {
      this.notification.error('Document and selfie are required.');
      return;
    }
    if (!this.birthDate()) {
      this.notification.error('Birth date is required.');
      return;
    }

    const upload: VerificationUpload = {
      documentType: this.documentType(),
      birthDate: this.birthDate(),
      documentFront: front,
      documentBack: this.documentBack(),
      selfie,
      consentVersion: this.siteConfig.value('verification_consent_version', ''),
    };

    this.submitting.set(true);
    const target = this.target();
    const request$ =
      target === 'ACCOUNT'
        ? this.api.submitAccount(upload)
        : this.api.submitProfile(target, upload);

    request$.subscribe({
      next: () => {
        this.submitting.set(false);
        this.resetForm();
        this.notification.success('Verification submitted. We will review it shortly.');
        this.load();
      },
      error: (error: unknown) => {
        this.submitting.set(false);
        console.error('Error submitting verification', error);
        this.notification.error(
          this.errorMessage(
            error,
            'Could not submit the verification. Check the files and try again.',
          ),
        );
      },
    });
  }

  isTargetVerified(): boolean {
    const overview = this.overview();
    if (!overview) {
      return false;
    }
    const target = this.target();
    if (target === 'ACCOUNT') {
      return overview.accountVerified;
    }
    return (overview.verifiedProfileIds ?? []).includes(target);
  }

  supportUrl(): string {
    const raw = this.overview()?.supportWhatsapp?.replace(/\D/g, '') ?? '';
    return raw ? `https://wa.me/${raw}` : '';
  }

  appeal(request: VerificationRequest): void {
    if (this.appealBusy() !== null) {
      return;
    }
    const reason = window.prompt(
      'Cuéntanos por qué crees que la decisión fue incorrecta (máximo 500 caracteres)',
      '',
    );
    if (!reason || !reason.trim()) {
      return;
    }
    this.appealBusy.set(request.id);
    this.api.submitAppeal(request.id, reason.trim()).subscribe({
      next: () => {
        this.appealBusy.set(null);
        this.notification.success('Apelación enviada. Nuestro equipo la revisará.');
        this.load();
      },
      error: (error: unknown) => {
        this.appealBusy.set(null);
        console.error('Error submitting appeal', error);
        this.notification.error(this.errorMessage(error, 'No se pudo enviar la apelación.'));
      },
    });
  }

  retryVerification(): void {
    this.trustAccepted.set(false);
    this.ageResult.set(null);
    this.resetForm();
  }

  asNumber(value: string): number {
    return Number(value);
  }

  targetLabel(target: 'ACCOUNT' | number): string {
    if (target === 'ACCOUNT') {
      return 'Account (responsible person)';
    }
    const profile = this.profiles().find((item) => Number(item.id) === target);
    return profile ? `Profile: ${profile.profileName}` : `Profile ${target}`;
  }

  private resetForm(): void {
    this.birthDate.set('');
    this.documentFront.set(null);
    this.documentBack.set(null);
    this.selfie.set(null);
  }

  private errorMessage(error: unknown, fallback: string): string {
    const body = (error as { error?: { message?: string } } | null)?.error;
    return body?.message?.trim() ? body.message : fallback;
  }
}
