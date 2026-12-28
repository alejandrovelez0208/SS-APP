import { DatePipe } from '@angular/common';
import { Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { NotificationService } from '@shared/services/notification/notification.service';
import { DialogService } from '@shared/services/dialog/dialog.service';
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
  private readonly dialog = inject(DialogService);
  readonly siteConfig = inject(SiteConfigService);
  private readonly appOptions = inject(AppOptionsService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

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
  readonly diditPending = signal(false);
  readonly diditUrl = signal<string | null>(null);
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
    const diditReturn = this.route.snapshot.queryParamMap.get('didit') === 'return';
    if (diditReturn) {
      this.diditPending.set(true);
      this.load(false, () => this.refreshPendingDidit(false));
      void this.router.navigate([], {
        relativeTo: this.route,
        queryParams: { didit: null },
        queryParamsHandling: 'merge',
        replaceUrl: true,
      });
    } else {
      this.load();
    }
    this.registerDiditRefreshListeners();
  }

  load(silent = false, onLoaded?: () => void): void {
    if (!silent) {
      this.loading.set(true);
      this.error.set(null);
    }

    this.api.getOverview().subscribe({
      next: (overview) => {
        this.overview.set(overview);
        this.loading.set(false);
        onLoaded?.();
      },
      error: (error: unknown) => {
        console.error('Error loading verification', error);
        if (!silent) {
          this.error.set('No se pudo cargar tu estado de verificación.');
        }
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
      this.notification.error('Selecciona una selfie primero.');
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
            ? 'Edad verificada. Ya puedes publicar.'
            : 'Necesitamos revisar tu documento. Continúa con Didit.',
        );
        if (result.result === 'PASS') {
          void this.state.load();
        }
      },
      error: (error: unknown) => {
        this.ageChecking.set(false);
        console.error('Error checking age', error);
        this.notification.error(this.errorMessage(error, 'No se pudo comprobar la edad.'));
      },
    });
  }

  startDidit(): void {
    if (this.diditBusy()) {
      return;
    }

    this.diditBusy.set(true);
    const target = this.target();
    // Debe abrirse dentro del gesto del usuario para evitar el bloqueo de popups.
    const pendingTab = typeof window === 'undefined' ? null : window.open('about:blank', '_blank');

    this.api.createDiditSession(target === 'ACCOUNT' ? undefined : target).subscribe({
      next: (session) => {
        this.diditBusy.set(false);
        if (!this.isSafeDiditUrl(session.url)) {
          this.closeTab(pendingTab);
          this.notification.error('Didit devolvió una dirección de verificación no válida.');
          return;
        }
        this.diditPending.set(true);
        if (pendingTab) {
          try {
            pendingTab.opener = null;
          } catch {
            // Algunos navegadores no permiten tocar opener en ventanas ya navegadas.
          }
          try {
            pendingTab.location.href = session.url;
            this.diditUrl.set(null);
          } catch {
            this.diditUrl.set(session.url);
          }
        } else {
          this.diditUrl.set(session.url);
        }
        this.load(true);
      },
      error: (error: unknown) => {
        this.diditBusy.set(false);
        this.closeTab(pendingTab);
        console.error('Error starting Didit session', error);
        this.notification.error(
          this.errorMessage(
            error,
            'No se pudo iniciar la verificación automática. Prueba el formulario manual.',
          ),
        );
      },
    });
  }

  refreshPendingDidit(silent = false): void {
    if (this.refreshingId() !== null || this.loading()) {
      return;
    }

    const pending = this.pendingDiditRequest();
    if (pending) {
      this.refreshRequest(pending, silent);
      return;
    }

    if (!silent) {
      this.load(false, () => {
        const refreshed = this.pendingDiditRequest();
        if (refreshed) {
          this.refreshRequest(refreshed, false);
        } else {
          this.diditPending.set(false);
        }
      });
    }
  }

  refreshRequest(request: VerificationRequest, silent = false): void {
    if (this.refreshingId() !== null) {
      return;
    }

    this.refreshingId.set(request.id);
    this.api.refreshDidit(request.id).subscribe({
      next: (updated) => {
        this.refreshingId.set(null);
        if (!silent) {
          this.notification.success(`Estado: ${updated.status}`);
        }
        this.load(silent);
        if (updated.status !== 'PENDING') {
          this.diditPending.set(false);
          this.diditUrl.set(null);
          void this.state.load();
        }
      },
      error: (error: unknown) => {
        this.refreshingId.set(null);
        console.error('Error refreshing Didit status', error);
        if (!silent) {
          this.notification.error(
            this.errorMessage(error, 'El proveedor aún no tiene resultado. Intenta de nuevo en unos minutos.'),
          );
        }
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
      this.notification.error('El documento y la selfie son obligatorios.');
      return;
    }
    if (!this.birthDate()) {
      this.notification.error('La fecha de nacimiento es obligatoria.');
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
        this.notification.success('Verificación enviada. La revisaremos pronto.');
        this.load();
      },
      error: (error: unknown) => {
        this.submitting.set(false);
        console.error('Error submitting verification', error);
        this.notification.error(
          this.errorMessage(
            error,
            'No se pudo enviar la verificación. Revisa los archivos e intenta de nuevo.',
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
    this.dialog
      .openReason({
        title: 'Apelar decisión',
        message: 'Cuéntanos por qué crees que la decisión fue incorrecta.',
        label: 'Motivo de la apelación (máximo 500 caracteres)',
        placeholder: 'Explica brevemente por qué la decisión no es correcta',
        required: true,
        confirmText: 'Enviar apelación',
      })
      .subscribe((reason) => {
        if (!reason) {
          return;
        }
        this.appealBusy.set(request.id);
        this.api.submitAppeal(request.id, reason).subscribe({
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
      return 'Cuenta (persona responsable)';
    }
    const profile = this.profiles().find((item) => Number(item.id) === target);
    return profile ? `Profile: ${profile.profileName}` : `Profile ${target}`;
  }

  private pendingDiditRequest(): VerificationRequest | null {
    const requests = this.overview()?.requests ?? [];
    return (
      requests.find((request) => request.status === 'PENDING' && request.provider === 'DIDIT') ??
      null
    );
  }

  private registerDiditRefreshListeners(): void {
    if (typeof window === 'undefined' || typeof document === 'undefined') {
      return;
    }
    const onFocus = (): void => this.autoRefreshDidit();
    const onVisibilityChange = (): void => {
      if (document.visibilityState === 'visible') {
        this.autoRefreshDidit();
      }
    };
    window.addEventListener('focus', onFocus);
    document.addEventListener('visibilitychange', onVisibilityChange);
    this.destroyRef.onDestroy(() => {
      window.removeEventListener('focus', onFocus);
      document.removeEventListener('visibilitychange', onVisibilityChange);
    });
  }

  private autoRefreshDidit(): void {
    if (this.loading() || this.refreshingId() !== null) {
      return;
    }
    if (!this.diditPending() && !this.pendingDiditRequest()) {
      return;
    }
    this.refreshPendingDidit(true);
  }

  private isSafeDiditUrl(url: string): boolean {
    try {
      return new URL(url).protocol === 'https:';
    } catch {
      return false;
    }
  }

  private closeTab(tab: Window | null): void {
    if (!tab) {
      return;
    }
    try {
      if (!tab.closed) {
        tab.close();
      }
    } catch {
      // La pestaña ya no es accesible.
    }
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
