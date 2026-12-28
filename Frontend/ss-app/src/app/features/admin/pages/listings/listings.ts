import { Component, OnInit, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { NotificationService } from '@shared/services/notification/notification.service';
import { DialogService } from '@shared/services/dialog/dialog.service';
import {
  AdminListing,
  AdminListingsApiService,
} from '../../data-access/admin-listings-api.service';

@Component({
  selector: 'app-admin-listings',
  imports: [MatButtonModule, MatIconModule],
  templateUrl: './listings.html',
  styleUrls: ['../../styles/admin-page.css', './listings.css'],
})
export class AdminListings implements OnInit {
  private readonly api = inject(AdminListingsApiService);
  private readonly notification = inject(NotificationService);
  private readonly dialog = inject(DialogService);

  readonly listings = signal<AdminListing[]>([]);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);
  readonly busyId = signal<number | null>(null);

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.api.pending().subscribe({
      next: (items) => {
        this.listings.set(items);
        this.loading.set(false);
      },
      error: (error: unknown) => {
        console.error('Error loading pending listings', error);
        this.error.set('No se pudieron cargar los anuncios en revisión.');
        this.loading.set(false);
      },
    });
  }

  approve(item: AdminListing): void {
    this.busyId.set(item.id);
    this.api.approve(item.id).subscribe({
      next: () => {
        this.busyId.set(null);
        this.listings.update((items) => items.filter((row) => row.id !== item.id));
        this.notification.success('Anuncio aprobado y publicado.');
      },
      error: (error: unknown) => {
        this.busyId.set(null);
        console.error('Error approving listing', error);
        this.notification.error('No se pudo aprobar el anuncio.');
      },
    });
  }

  reject(item: AdminListing): void {
    this.dialog
      .openReason({
        title: 'Rechazar anuncio',
        message: 'El motivo será visible para la anunciante y quedará en la auditoría.',
        label: 'Motivo del rechazo',
        placeholder: 'Ej. Fotos borrosas o datos incompletos',
        required: true,
        confirmText: 'Rechazar anuncio',
      })
      .subscribe((reason) => {
        if (!reason) {
          return;
        }
        this.busyId.set(item.id);
        this.api.reject(item.id, reason).subscribe({
          next: () => {
            this.busyId.set(null);
            this.listings.update((items) => items.filter((row) => row.id !== item.id));
            this.notification.success('Anuncio rechazado.');
          },
          error: (error: unknown) => {
            this.busyId.set(null);
            console.error('Error rejecting listing', error);
            this.notification.error('No se pudo rechazar el anuncio.');
          },
        });
      });
  }
}
