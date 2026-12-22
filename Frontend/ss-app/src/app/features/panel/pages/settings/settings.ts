import { CurrencyPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatSlideToggleModule } from '@angular/material/slide-toggle';
import { AuthApiService } from '@core/auth/auth-api.service';
import { AuthSessionService } from '@core/auth/auth-session.service';
import { DialogService } from '@shared/services/dialog/dialog.service';
import { NotificationService } from '@shared/services/notification/notification.service';
import { ProfileStateService } from '../../data-access/profile-state.service';
import { Subscription, SubscriptionApiService } from '../../data-access/subscription-api.service';
import { ChangePassword } from '@shared/components/change-password/change-password';

@Component({
  selector: 'app-panel-settings',
  imports: [
    ChangePassword,
    CurrencyPipe,
    MatButtonModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatSlideToggleModule,
    ReactiveFormsModule,
  ],
  templateUrl: './settings.html',
  styleUrls: ['../../styles/panel-page.css', './settings.css'],
})
export class Settings {
  private readonly state = inject(ProfileStateService);
  private readonly dialog = inject(DialogService);
  private readonly notification = inject(NotificationService);
  private readonly authApi = inject(AuthApiService);
  private readonly auth = inject(AuthSessionService);
  private readonly subscriptionApi = inject(SubscriptionApiService);

  readonly subscription = signal<Subscription | null>(null);

  constructor() {
    this.subscriptionApi.getMySubscription().subscribe({
      next: (subscription) => this.subscription.set(subscription),
      error: (error: unknown) => console.error('Error loading subscription', error),
    });
  }

  readonly account = this.state.account;
  readonly isAgency = this.state.isAgency;

  readonly notifications = new FormGroup({
    emailUpdates: new FormControl(true, { nonNullable: true }),
    newMessages: new FormControl(true, { nonNullable: true }),
    marketing: new FormControl(false, { nonNullable: true }),
  });

  saveAccount(): void {
    localStorage.setItem('ss.notificationPreferences', JSON.stringify(this.notifications.getRawValue()));
    this.notification.success('Ajustes de cuenta guardados.');
  }

  statusLabel(status: string): string {
    switch ((status || '').toUpperCase()) {
      case 'ACTIVE':
        return 'Activo';
      case 'PENDING':
        return 'Pendiente';
      case 'CANCELLED':
      case 'CANCELED':
        return 'Cancelado';
      case 'EXPIRED':
        return 'Vencido';
      default:
        return status || '';
    }
  }

  deleteAccount(): void {
    this.dialog
      .openConfirmation(
        '¿Eliminar cuenta?',
        'Esta acción elimina permanentemente tu cuenta, perfil y fotos. No se puede deshacer.',
        'Eliminar',
        'Cancelar',
        'danger',
      )
      .subscribe((confirmed) => {
        if (!confirmed) {
          return;
        }
        this.authApi.deleteAccount().subscribe({
          next: () => {
            this.notification.success('Cuenta eliminada.');
            this.auth.logout();
          },
          error: (error: unknown) => {
            console.error('Error deleting account', error);
            this.notification.error('No se pudo eliminar la cuenta. Intenta de nuevo.');
          },
        });
      });
  }
}
