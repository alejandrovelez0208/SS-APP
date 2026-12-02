import { Component, OnInit, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { BrandLogo } from '@shared/components/brand-logo/brand-logo';
import { AuthApiService } from '@core/auth/auth-api.service';

type VerifyState = 'loading' | 'success' | 'error';

@Component({
  selector: 'app-verify-email',
  imports: [BrandLogo, MatButtonModule, MatCardModule, MatIconModule, RouterLink],
  templateUrl: './verify-email.html',
  styleUrls: [
    '../../../shared/styles/form-field.css',
    '../login/login.css',
  ],
})
export class VerifyEmail implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly authApi = inject(AuthApiService);

  readonly state = signal<VerifyState>('loading');
  readonly message = signal('Verifying your email…');

  ngOnInit(): void {
    const token = this.route.snapshot.queryParamMap.get('token');

    if (!token) {
      this.state.set('error');
      this.message.set('This verification link is invalid or incomplete.');
      return;
    }

    this.authApi.verifyEmail(token).subscribe({
      next: (response) => {
        const message = (response as { message?: string })?.message;
        this.state.set('success');
        this.message.set(message ?? 'Your email was verified successfully.');
      },
      error: (error) => {
        this.state.set('error');
        this.message.set(
          error?.error?.error ?? 'This verification link is invalid or expired.',
        );
      },
    });
  }
}
