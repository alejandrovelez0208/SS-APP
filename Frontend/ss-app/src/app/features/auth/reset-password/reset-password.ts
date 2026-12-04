import { Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import {
  FormBuilder,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { BrandLogo } from '@shared/components/brand-logo/brand-logo';
import { AuthApiService } from '@core/auth/auth-api.service';
import { passwordMatchValidator } from '@shared/validators/password-match.validator';

@Component({
  selector: 'app-reset-password',
  imports: [
    BrandLogo,
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    ReactiveFormsModule,
    RouterLink,
  ],
  templateUrl: './reset-password.html',
  styleUrls: [
    '../../../shared/styles/form-field.css',
    '../login/login.css',
  ],
})
export class ResetPassword {
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly authApi = inject(AuthApiService);
  private readonly destroyRef = inject(DestroyRef);

  readonly loading = signal(false);
  readonly done = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly token = this.route.snapshot.queryParamMap.get('token') ?? '';

  readonly form = this.fb.group({
    newPassword: ['', [Validators.required, Validators.minLength(8)]],
    confirmPassword: [
      '',
      [Validators.required, passwordMatchValidator('newPassword')],
    ],
  });

  constructor() {
    this.form.controls.newPassword.valueChanges
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() =>
        this.form.controls.confirmPassword.updateValueAndValidity(),
      );
  }

  submit(): void {
    if (!this.token) {
      this.errorMessage.set('This password reset link is invalid or incomplete.');
      return;
    }
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.loading.set(true);
    this.errorMessage.set(null);

    this.authApi
      .resetPassword(this.token, this.form.controls.newPassword.value ?? '')
      .subscribe({
        next: () => {
          this.loading.set(false);
          this.done.set(true);
        },
        error: (error) => {
          this.loading.set(false);
          this.errorMessage.set(
            error?.error?.error ?? 'Could not reset the password. The link may have expired.',
          );
        },
      });
  }
}
