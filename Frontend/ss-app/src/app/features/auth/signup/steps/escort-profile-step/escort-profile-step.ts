import {
  ChangeDetectorRef,
  Component,
  EventEmitter,
  inject,
  Input,
  Output,
  signal,
} from '@angular/core';
import { FormGroup, ReactiveFormsModule } from '@angular/forms';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { NotificationService } from '@shared/services/notification/notification.service';
import { AuthSessionService } from '@core/auth/auth-session.service';
import { StepActions } from '@shared/components/step-actions/step-actions';
import { SignupAccountService } from '@features/auth/signup/data-access/signup-account.service';
import { CredentialsStep } from '../credentials-step/credentials-step';

/**
 * Registro minimo (RF-42):
 *  - Paso 0: usuario (userName).
 *  - Paso 1: email + contrasena -> se crea la cuenta y el perfil borrador.
 *  - Paso 2: alias publico + fecha de nacimiento (privada, 18+) -> se guarda
 *    el perfil y se entra al panel.
 * El resto de datos de la persona se completan en "Mi perfil" y los del
 * anuncio en el asistente de "Mis anuncios".
 */
@Component({
  selector: 'app-escort-profile-step',
  imports: [
    CredentialsStep,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    ReactiveFormsModule,
    StepActions,
  ],
  templateUrl: './escort-profile-step.html',
  styleUrls: [
    '../../../../../shared/styles/step-divider.css',
    '../../../../../shared/styles/form-field.css',
    './escort-profile-step.css',
  ],
})
export class EscortProfileStep {
  @Input() escortProfileform!: FormGroup;
  @Input() accountType = 'independent';
  @Output() backToProfileType = new EventEmitter<void>();

  private readonly signupAccount = inject(SignupAccountService);
  private readonly notification = inject(NotificationService);
  private readonly session = inject(AuthSessionService);
  private readonly cdr = inject(ChangeDetectorRef);

  currentStep = 0;
  readonly registering = signal(false);
  readonly finishing = signal(false);

  continue(): void {
    // Paso 1 = email + password: se crea la cuenta y el perfil borrador.
    if (this.currentStep === 1) {
      this.registerAccount();
      return;
    }

    // Paso 2 = alias + fecha de nacimiento: guardar y entrar al panel.
    if (this.currentStep === 2) {
      this.finishMinimalSignup();
      return;
    }

    this.advance();
  }

  back(): void {
    if (this.currentStep === 0) {
      this.backToProfileType.emit();
      return;
    }

    this.currentStep--;
  }

  get personDataValid(): boolean {
    return (
      this.escortProfileform.get('nameCompanion')?.valid === true &&
      this.escortProfileform.get('birthDate')?.valid === true
    );
  }

  private advance(): void {
    this.currentStep++;
    this.cdr.detectChanges();
  }

  private registerAccount(): void {
    if (this.registering()) {
      return;
    }
    if (this.escortProfileform.get('termsAccepted')?.value !== true) {
      this.notification.error('Debes aceptar los términos y la política de privacidad.');
      return;
    }

    this.registering.set(true);
    this.signupAccount.register(this.escortProfileform, this.accountType).subscribe({
      next: () => {
        this.registering.set(false);
        this.advance();
      },
      error: (error: unknown) => {
        this.registering.set(false);
        console.error('Error creating account', error);
        this.notification.error('No se pudo crear tu cuenta. Intenta de nuevo.');
      },
    });
  }

  private finishMinimalSignup(): void {
    if (this.finishing() || !this.personDataValid) {
      return;
    }

    this.finishing.set(true);
    this.signupAccount
      .saveProgress(this.escortProfileform)
      .subscribe({
        next: () => {
          this.finishing.set(false);
          this.notification.success('Registro completado.');
          this.session.finishSignup();
        },
        error: (error: unknown) => {
          this.finishing.set(false);
          console.error('Error completing registration', error);
          this.notification.error('No se pudo completar tu registro. Intenta de nuevo.');
        },
      });
  }
}
