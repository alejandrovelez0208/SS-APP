import { Component, OnInit, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { NotificationService } from '@shared/services/notification/notification.service';
import { AdminZone, AdminZonesApiService } from '../../data-access/admin-zones-api.service';

@Component({
  selector: 'app-admin-zones',
  imports: [MatButtonModule, MatIconModule],
  templateUrl: './zones.html',
  styleUrls: ['../../styles/admin-page.css', '../../styles/admin-material.css', './zones.css'],
})
export class AdminZones implements OnInit {
  private readonly api = inject(AdminZonesApiService);
  private readonly notification = inject(NotificationService);

  readonly zones = signal<AdminZone[]>([]);
  readonly loading = signal(false);
  readonly error = signal<string | null>(null);
  readonly savingId = signal<number | null>(null);

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.api.listZones().subscribe({
      next: (zones) => {
        this.zones.set(zones);
        this.loading.set(false);
      },
      error: (error: unknown) => {
        this.error.set(this.errorMessage(error, 'No se pudieron cargar las zonas.'));
        this.loading.set(false);
      },
    });
  }

  toggle(zone: AdminZone): void {
    if (this.savingId() !== null) {
      return;
    }
    const nextActive = !zone.active;
    this.savingId.set(zone.id);
    this.api.setActive(zone.id, nextActive).subscribe({
      next: (updated) => {
        this.zones.update((items) =>
          items.map((item) => (item.id === updated.id ? updated : item)),
        );
        this.savingId.set(null);
        this.notification.success(
          updated.active
            ? `Zona "${updated.name}" visible en el sitio.`
            : `Zona "${updated.name}" oculta del sitio.`,
        );
      },
      error: (error: unknown) => {
        this.savingId.set(null);
        this.notification.error(
          this.errorMessage(error, 'No se pudo actualizar la visibilidad de la zona.'),
        );
      },
    });
  }

  private errorMessage(error: unknown, fallback: string): string {
    if (error && typeof error === 'object' && 'error' in error) {
      const body = (error as { error?: unknown }).error;
      if (body && typeof body === 'object' && 'error' in body) {
        const message = (body as { error?: unknown }).error;
        if (typeof message === 'string' && message.trim()) {
          return message.trim();
        }
      }
    }
    return fallback;
  }
}
