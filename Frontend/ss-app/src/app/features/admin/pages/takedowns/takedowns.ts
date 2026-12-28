import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { DialogService } from '@shared/services/dialog/dialog.service';
import { NotificationService } from '@shared/services/notification/notification.service';
import { AdminTakedown, AdminTakedownsApiService } from '../../data-access/admin-takedowns-api.service';

@Component({
  selector: 'app-admin-takedowns',
  imports: [DatePipe, MatButtonModule, MatIconModule],
  templateUrl: './takedowns.html',
  styleUrls: ['../../styles/admin-page.css', '../../styles/admin-material.css', './takedowns.css'],
})
export class AdminTakedowns implements OnInit {
  private readonly api = inject(AdminTakedownsApiService);
  private readonly notification = inject(NotificationService);
  private readonly dialog = inject(DialogService);
  readonly items = signal<AdminTakedown[]>([]);
  readonly loading = signal(false);
  readonly savingId = signal<number | null>(null);

  ngOnInit(): void { this.load(); }

  load(): void {
    this.loading.set(true);
    this.api.list().subscribe({
      next: (items) => { this.items.set(items); this.loading.set(false); },
      error: () => this.loading.set(false),
    });
  }

  restore(item: AdminTakedown): void {
    this.dialog
      .openConfirmation(
        'Restaurar publicación',
        'La publicación y sus anuncios volverán a estar disponibles según su estado anterior. ¿Deseas continuar?',
        'Restaurar',
        'Cancelar',
        'warning',
      )
      .subscribe((confirmed) => {
        if (!confirmed) {
          return;
        }
        this.savingId.set(item.id);
        this.api.restore(item.id).subscribe({
          next: (updated) => {
            this.savingId.set(null);
            this.items.update((items) => items.map((row) => row.id === updated.id ? updated : row));
            this.notification.success('Publicación restaurada.');
          },
          error: () => {
            this.savingId.set(null);
            this.notification.error('No se pudo restaurar la publicación.');
          },
        });
      });
  }
}
