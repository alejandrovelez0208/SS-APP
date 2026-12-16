import { ChangeDetectorRef, Component } from '@angular/core';
import {
  AbstractControl,
  FormBuilder,
  FormGroup,
  ReactiveFormsModule,
  ValidationErrors,
  Validators,
} from '@angular/forms';
import { MatCardModule } from '@angular/material/card';
import { BrandLogo } from '@shared/components/brand-logo/brand-logo';
import { StepActions } from '@shared/components/step-actions/step-actions';
import {
  MEMBER_SIGNUP_ENABLED,
  PROFILE_TYPE_OPTIONS,
  ProfileType,
} from './constants/signup-fields';
import { createCredentialsFormGroup } from './steps/credentials-step/credentials-form.factory';
import { EscortStep } from './steps/escort-step/escort-step';
import { MemberStep } from './steps/member-step/member-step';

/** Valida que la fecha de nacimiento (privada) corresponda a una persona mayor de edad (18+). */
export function adultBirthDateValidator(control: AbstractControl): ValidationErrors | null {
  const value = control.value;
  if (!value) {
    return null;
  }

  const birth = new Date(value);
  if (Number.isNaN(birth.getTime())) {
    return { invalidDate: true };
  }

  const today = new Date();
  let age = today.getFullYear() - birth.getFullYear();
  const monthDiff = today.getMonth() - birth.getMonth();
  if (monthDiff < 0 || (monthDiff === 0 && today.getDate() < birth.getDate())) {
    age--;
  }

  return age >= 18 ? null : { underage: true };
}

/**
 * Registro minimo (RF-42): solo credenciales, alias y fecha de nacimiento.
 * Los demas datos de la persona se completan en el panel ("Mi perfil") y los
 * datos del anuncio en el asistente de "Mis anuncios".
 */
@Component({
  selector: 'app-signup',
  imports: [BrandLogo, EscortStep, MatCardModule, MemberStep, ReactiveFormsModule, StepActions],
  templateUrl: './signup.html',
  styleUrl: './signup.css',
})
export class Signup {
  readonly profileOptions = PROFILE_TYPE_OPTIONS.filter(
    (option) => option.value !== 'member' || MEMBER_SIGNUP_ENABLED,
  );
  readonly memberSignupEnabled = MEMBER_SIGNUP_ENABLED;

  signupForm: FormGroup;
  currentStep = 0;
  selectedType: ProfileType | null = null;


  constructor(
    private readonly fb: FormBuilder,
    private readonly cdr: ChangeDetectorRef,
  ) {
    this.signupForm = this.fb.group({
      member: this.fb.group({
        ...createCredentialsFormGroup().controls,
        identity: ['', [Validators.required]],
        preferences: ['', [Validators.required]],
      }),
      escort: this.fb.group({
        accountType: ['', [Validators.required]],
        escortProfile: this.fb.group({
          ...createCredentialsFormGroup().controls,
          nameCompanion: ['', [Validators.required, Validators.maxLength(70)]],
          birthDate: ['', [Validators.required, adultBirthDateValidator]],
        }),
      }),
    });
  }


  get memberForm(): FormGroup {
    return this.signupForm.get('member') as FormGroup;
  }

  get escortForm(): FormGroup {
    return this.signupForm.get('escort') as FormGroup;
  }

  selectType(type: ProfileType): void {
    this.selectedType = type;

    if (type === 'independent' || type === 'agency') {
      this.escortForm.get('accountType')?.setValue(type);
    }
  }

  continue(): void {
    if (!this.selectedType) return;

    this.currentStep++;
    this.cdr.detectChanges();
  }

  back(): void {
    if (this.currentStep === 0) return;

    this.currentStep--;
    this.cdr.detectChanges();
  }

  private get escortProfileForm(): FormGroup {
    return this.signupForm.get('escort.escortProfile') as FormGroup;
  }

}
