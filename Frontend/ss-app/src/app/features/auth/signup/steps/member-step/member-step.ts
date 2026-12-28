import { Component, EventEmitter, Input, Output, inject, signal } from '@angular/core';
import { FormGroup, ReactiveFormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatSelectModule } from '@angular/material/select';
import { AuthSessionService } from '@core/auth/auth-session.service';
import { NotificationService } from '@shared/services/notification/notification.service';
import { StepActions } from '@shared/components/step-actions/step-actions';
import { GENDER_OPTIONS } from '../../constants/gender';
import { PREFERENCE_OPTIONS } from '../../constants/preference';
import { CredentialsStep } from '../credentials-step/credentials-step';
import { SignupAccountService } from '../../data-access/signup-account.service';

@Component({
  selector: 'app-member-step',
  imports: [
    CredentialsStep,
    MatButtonModule,
    MatFormFieldModule,
    MatIconModule,
    MatSelectModule,
    ReactiveFormsModule,
    StepActions,
  ],
  templateUrl: './member-step.html',
  styleUrls: [
    '../../../../../shared/styles/form-field.css',
    '../../../../../shared/styles/avatar-upload.css',
    './member-step.css',
  ],
})
export class MemberStep {
  @Input() memberform!: FormGroup;
  @Output() backToProfileType = new EventEmitter<void>();

  private readonly signupAccount = inject(SignupAccountService);
  private readonly session = inject(AuthSessionService);
  private readonly notification = inject(NotificationService);

  currentStep = 0;
  readonly genders = GENDER_OPTIONS;
  readonly preferences = PREFERENCE_OPTIONS;
  readonly previewUrl = signal<string | null>(null);
  readonly busy = signal(false);
  private avatarFile: File | null = null;

  continue(): void {
    this.currentStep++;
  }

  back(): void {
    if (this.currentStep === 0) {
      this.backToProfileType.emit();
      return;
    }

    this.currentStep--;
  }

  get validationCredentials(): boolean {
    if (this.currentStep === 2) {
      return (
        this.memberform.get('identity')?.valid === true &&
        this.memberform.get('preferences')?.valid === true &&
        this.memberform.get('termsAccepted')?.valid === true
      );
    }

    return (
      this.memberform.get('email')?.valid === true &&
      this.memberform.get('password')?.valid === true &&
      this.memberform.get('confirmPassword')?.valid === true
    );
  }

  submit(): void {
    if (this.busy() || !this.validationCredentials) {
      return;
    }

    this.busy.set(true);

    this.signupAccount.registerMember(this.memberform, this.avatarFile).subscribe({
      next: () => {
        this.notification.success(
          'Cuenta creada. Revisa tu correo para verificarla antes de iniciar sesión.',
        );
        this.busy.set(false);
        this.session.finishSignup();
      },
      error: (error: unknown) => {
        console.error('Error creating member account', error);
        this.notification.error('No se pudo crear la cuenta. Intenta de nuevo.');
        this.busy.set(false);
      },
    });
  }

  onFileSelected(event: Event): void {
    const file = (event.target as HTMLInputElement).files?.[0];

    if (!file) return;

    this.avatarFile = file;

    const reader = new FileReader();
    reader.onload = () => {
      this.previewUrl.set(typeof reader.result === 'string' ? reader.result : null);
    };
    reader.readAsDataURL(file);
  }
}
