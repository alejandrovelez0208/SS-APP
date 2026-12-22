import { Component, OnInit, signal } from '@angular/core';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { BrandLogo } from '@shared/components/brand-logo/brand-logo';
import { AuthSessionService } from '@core/auth/auth-session.service';
import { AuthApiService } from '@core/auth/auth-api.service';
import { ErrorHandlerService } from '@core/error/error-handler.service';
import { NotificationService } from '@shared/services/notification/notification.service';

@Component({
  selector: 'app-login',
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
  templateUrl: './login.html',
  styleUrls: ['../../../shared/styles/form-field.css', './login.css'],
})
export class Login implements OnInit {
  loginForm: FormGroup;
  hidePassword = true;
  loading = signal(false);
  showResendLink = signal(false);
  userEmail = '';

  constructor(
    private readonly fb: FormBuilder,
    private readonly authService: AuthSessionService,
    private readonly authApi: AuthApiService,
    private readonly router: Router,
    private readonly route: ActivatedRoute,
    private readonly notification: NotificationService,
    private readonly errorHandlerService: ErrorHandlerService,
  ) {
    this.loginForm = this.fb.group({
      email: ['', [Validators.required, Validators.email]],
      password: ['', [Validators.required]],
    });
  }

  ngOnInit(): void {
    if (this.route.snapshot.queryParamMap.get('verify') === 'sent') {
      this.notification.success(
        'Cuenta creada. Revisa tu correo para verificarla antes de iniciar sesión.',
      );
    }

    if (this.authService.isLoggedIn()) {
      this.authService.redirectBasedOnRole();
    }
  }

  submit(): void {
    this.loading.set(true);
    const formData = this.loginForm.value;
    const authData = {
      email: formData.email?.trim().toLowerCase(),
      password: formData.password,
    };

    this.authService.login(authData).subscribe({
      next: (response: any) => {
        this.loading.set(false);
        this.authService.redirectBasedOnRole();
        this.notification.success(response.message || 'Inicio de sesión exitoso.');
      },
      error: (err) => {
        this.loading.set(false);
        const errorMsg = err.error?.error || 'No se pudo iniciar sesión. Revisa tus credenciales.';

        if (err.status === 403 && (errorMsg.toLowerCase().includes('verify') || errorMsg.toLowerCase().includes('verifica'))) {
          this.showResendLink.set(true);
          this.userEmail = this.loginForm.value.email;
        } else {
          this.showResendLink.set(false);
        }
        this.notification.error(errorMsg);
      },
    });
  }

  resendVerification(): void {
    if (!this.userEmail) {
      this.notification.error('Ingresa tu correo electrónico');
      return;
    }

    this.showResendLink.set(false);
    this.loading.set(true);
    this.authApi.resendVerificationEmail(this.userEmail).subscribe({
      next: (response: any) => {
        this.loading.set(false);
        this.notification.success(
          response.message || 'Correo de verificación enviado. Revisa tu bandeja de entrada.',
        );
      },
      error: (err) => {
        this.loading.set(false);
        this.errorHandlerService.handle(
          err,
          'No se pudo enviar el correo de verificación. Intenta de nuevo.',
        );
      },
    });
  }

  forgot(): void {
    this.router.navigate(['/forgot-password']);
  }
}
