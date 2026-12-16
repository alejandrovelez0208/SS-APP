import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FormControl, FormGroup, Validators } from '@angular/forms';
import { of } from 'rxjs';
import { SignupAccountService } from '@features/auth/signup/data-access/signup-account.service';
import { AuthSessionService } from '@core/auth/auth-session.service';
import { NotificationService } from '@shared/services/notification/notification.service';
import { EscortProfileStep } from './escort-profile-step';
import { adultBirthDateValidator } from '../../signup';

function createMinimalProfileForm(): FormGroup {
  return new FormGroup({
    userName: new FormControl(''),
    email: new FormControl(''),
    password: new FormControl(''),
    confirmPassword: new FormControl(''),
    nameCompanion: new FormControl('', [Validators.required]),
    birthDate: new FormControl('', [Validators.required, adultBirthDateValidator]),
  });
}

describe('EscortProfileStep (registro mínimo RF-42)', () => {
  let component: EscortProfileStep;
  let fixture: ComponentFixture<EscortProfileStep>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [EscortProfileStep],
      providers: [
        {
          provide: SignupAccountService,
          useValue: { register: () => of(null), saveProgress: () => of(null) },
        },
        {
          provide: NotificationService,
          useValue: { success: () => undefined, error: () => undefined },
        },
        { provide: AuthSessionService, useValue: { finishSignup: () => undefined } },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(EscortProfileStep);
    component = fixture.componentInstance;
    component.escortProfileform = createMinimalProfileForm();
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should render credentials on the first steps', () => {
    expect(fixture.nativeElement.querySelector('app-credentials-step')).toBeTruthy();
  });

  it('should render alias and birthDate on step 2 and no ad/profile section fields', () => {
    const stepFixture = TestBed.createComponent(EscortProfileStep);
    stepFixture.componentInstance.escortProfileform = createMinimalProfileForm();
    stepFixture.componentInstance.currentStep = 2;
    stepFixture.detectChanges();

    const el: HTMLElement = stepFixture.nativeElement;
    expect(el.querySelector('input[formcontrolname="nameCompanion"]')).toBeTruthy();
    expect(el.querySelector('input[formcontrolname="birthDate"]')).toBeTruthy();
    expect(el.querySelector('app-basics-step')).toBeFalsy();
    expect(el.querySelector('app-physical-step')).toBeFalsy();
    expect(el.querySelector('app-contact-step')).toBeFalsy();
    expect(el.querySelector('app-photos-step')).toBeFalsy();
    expect(el.querySelector('input[formcontrolname="phone"]')).toBeFalsy();
  });

  it('should block under-18 birth dates', () => {
    const form = createMinimalProfileForm();
    form.get('nameCompanion')?.setValue('Valentina');

    const today = new Date();
    const underage = new Date(today.getFullYear() - 16, today.getMonth(), today.getDate());
    form.get('birthDate')?.setValue(underage.toISOString().slice(0, 10));
    expect(form.get('birthDate')?.hasError('underage')).toBe(true);

    const adult = new Date(today.getFullYear() - 25, today.getMonth(), today.getDate());
    form.get('birthDate')?.setValue(adult.toISOString().slice(0, 10));
    expect(form.get('birthDate')?.valid).toBe(true);
  });
});
