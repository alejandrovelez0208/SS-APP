import { Component, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { AuthApiService } from '@core/auth/auth-api.service';
import { NotificationService } from '@shared/services/notification/notification.service';
import { passwordMatchValidator } from '@shared/validators/password-match.validator';

@Component({
  selector: 'app-change-password',
  imports: [
    MatButtonModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    ReactiveFormsModule,
  ],
  templateUrl: './change-password.html',
  styleUrl: './change-password.css',
})
export class ChangePassword {
  private readonly authApi = inject(AuthApiService);
  private readonly notification = inject(NotificationService);

  readonly saving = signal(false);
  hideCurrent = true;
  hideNew = true;
  hideConfirm = true;

  readonly form = new FormGroup({
    currentPassword: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    newPassword: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    confirmPassword: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, passwordMatchValidator('newPassword')],
    }),
  });

  submit(): void {
    if (this.saving()) {
      return;
    }

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const { currentPassword, newPassword } = this.form.getRawValue();
    this.saving.set(true);

    this.authApi.changePassword(currentPassword, newPassword).subscribe({
      next: () => {
        this.saving.set(false);
        this.form.reset();
        this.notification.success('Contraseña actualizada.');
      },
      error: (error: unknown) => {
        this.saving.set(false);
        const message =
          (error as { error?: { error?: string } })?.error?.error ??
          'No se pudo actualizar la contraseña. Revisa tu contraseña actual.';
        this.notification.error(message);
      },
    });
  }
}
