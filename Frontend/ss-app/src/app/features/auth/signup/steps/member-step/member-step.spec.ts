import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FormControl, FormGroup } from '@angular/forms';
import { of } from 'rxjs';
import { AuthSessionService } from '@core/auth/auth-session.service';
import { NotificationService } from '@shared/services/notification/notification.service';
import { SignupAccountService } from '../../data-access/signup-account.service';
import { MemberStep } from './member-step';

describe('MemberStep', () => {
  let component: MemberStep;
  let fixture: ComponentFixture<MemberStep>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [MemberStep],
      providers: [
        { provide: SignupAccountService, useValue: { registerMember: () => of(null) } },
        { provide: AuthSessionService, useValue: { logout: () => undefined } },
        { provide: NotificationService, useValue: { success: () => undefined, error: () => undefined } },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(MemberStep);
    component = fixture.componentInstance;
    component.memberform = new FormGroup({
      userName: new FormControl(''),
      email: new FormControl(''),
      password: new FormControl(''),
      confirmPassword: new FormControl(''),
      identity: new FormControl(''),
      preferences: new FormControl(''),
    });
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
