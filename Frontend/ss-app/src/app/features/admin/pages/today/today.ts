import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { NotificationService } from '@shared/services/notification/notification.service';
import { AdminSiteApiService } from '../../data-access/admin-site-api.service';
import { AdminOpsApiService, AdminToday as AdminTodayData, DiditBalance } from '../../data-access/admin-ops-api.service';

@Component({
  selector: 'app-admin-today',
  imports: [FormsModule, MatButtonModule, MatIconModule, RouterLink],
  templateUrl: './today.html',
  styleUrls: ['../../styles/admin-page.css', '../../styles/admin-material.css', './today.css'],
})
export class AdminToday implements OnInit {
  private readonly ops = inject(AdminOpsApiService);
  private readonly siteApi = inject(AdminSiteApiService);
  private readonly notification = inject(NotificationService);

  readonly today = signal<AdminTodayData | null>(null);
  readonly loading = signal(false);
  readonly balance = signal<DiditBalance | null>(null);
  readonly balanceInput = signal<string>('');
  readonly expiresInput = signal('');
  readonly savingBalance = signal(false);
  readonly settings = signal<Record<string, string>>({});
  readonly savingSettings = signal(false);

  readonly alertKeys = [
    'admin_alert_email',
    'admin_alert_whatsapp',
    'admin_digest_frequency',
    'admin_alert_pending_order_hours',
    'admin_alert_low_balance_checks',
    'admin_alert_webhook_failures',
  ];

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.ops.today().subscribe({
      next: (data) => {
        this.today.set(data);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
    this.ops.diditBalance().subscribe({
      next: (data) => {
        this.balance.set(data);
        this.balanceInput.set(data.balanceChecks == null ? '' : String(data.balanceChecks));
        this.expiresInput.set(data.creditExpiresAt ?? '');
      },
      error: () => this.balance.set(null),
    });
    this.siteApi.getSettings().subscribe({
      next: (settings) => this.settings.set({ ...settings }),
      error: () => undefined,
    });
  }

  saveBalance(): void {
    const raw = this.balanceInput().trim();
    const checks = raw === '' ? null : Number(raw);
    if (checks !== null && (!Number.isInteger(checks) || checks < 0)) {
      this.notification.error('Ingresa un saldo válido.');
      return;
    }
    this.savingBalance.set(true);
    this.ops.updateDiditBalance(checks, this.expiresInput().trim()).subscribe({
      next: (data) => {
        this.balance.set(data);
        this.savingBalance.set(false);
        this.notification.success('Saldo Didit actualizado.');
      },
      error: () => {
        this.savingBalance.set(false);
        this.notification.error('No se pudo actualizar el saldo Didit.');
      },
    });
  }

  setSetting(key: string, event: Event): void {
    const value = (event.target as HTMLInputElement).value;
    this.settings.update((current) => ({ ...current, [key]: value }));
  }

  saveAlertSettings(): void {
    const payload: Record<string, string> = {};
    for (const key of this.alertKeys) {
      payload[key] = this.settings()[key] ?? '';
    }
    this.savingSettings.set(true);
    this.siteApi.updateSettings(payload).subscribe({
      next: () => {
        this.savingSettings.set(false);
        this.notification.success('Avisos actualizados.');
      },
      error: () => {
        this.savingSettings.set(false);
        this.notification.error('No se pudieron guardar los avisos.');
      },
    });
  }
}
