import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { RouterLink } from '@angular/router';
import { BrandLogo } from '@shared/components/brand-logo/brand-logo';
import { AuthApiService } from '@core/auth/auth-api.service';
import { NotificationService } from '@shared/services/notification/notification.service';

@Component({
  selector: 'app-forgot-password',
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
  templateUrl: './forgot-password.html',
  styleUrls: [
    '../../../shared/styles/form-field.css',
    '../login/login.css',
  ],
})
export class ForgotPassword {
  private readonly fb = inject(FormBuilder);
  private readonly authApi = inject(AuthApiService);
  private readonly notification = inject(NotificationService);

  readonly loading = signal(false);
  readonly sent = signal(false);

  readonly form = this.fb.group({
    email: ['', [Validators.required, Validators.email]],
  });

  submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const email = this.form.controls.email.value?.trim().toLowerCase() ?? '';
    this.loading.set(true);

    this.authApi.forgotPassword(email).subscribe({
      next: () => {
        this.loading.set(false);
        this.sent.set(true);
        this.notification.success('Correo de recuperación enviado. Revisa tu bandeja de entrada.');
      },
      error: (error) => {
        this.loading.set(false);
        console.error('Error requesting password reset', error);
        this.notification.error(
          error?.error?.error ?? 'No se pudo enviar el correo de recuperación. Intenta de nuevo.',
        );
      },
    });
  }
}
