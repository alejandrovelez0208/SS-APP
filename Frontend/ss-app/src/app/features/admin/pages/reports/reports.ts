import { Component, OnInit, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatSelectModule } from '@angular/material/select';
import { RouterLink } from '@angular/router';
import { NotificationService } from '@shared/services/notification/notification.service';
import { DialogService } from '@shared/services/dialog/dialog.service';
import {
  AdminReportsApiService,
  ProfileReport,
  ReportStatus,
} from '../../data-access/admin-reports-api.service';

@Component({
  selector: 'app-admin-reports',
  imports: [MatButtonModule, MatIconModule, MatSelectModule, RouterLink],
  templateUrl: './reports.html',
  styleUrls: ['../../styles/admin-page.css', '../../styles/admin-material.css', './reports.css'],
})
export class AdminReports implements OnInit {
  private readonly api = inject(AdminReportsApiService);
  private readonly notification = inject(NotificationService);
  private readonly dialog = inject(DialogService);

  readonly reports = signal<ProfileReport[]>([]);
  readonly loading = signal(false);
  readonly error = signal<string | null>(null);
  readonly status = signal<ReportStatus | 'ALL'>('PENDING');
  readonly statuses: Array<ReportStatus | 'ALL'> = ['PENDING', 'REVIEWED', 'DISMISSED', 'ALL'];

  ngOnInit(): void {
    this.load();
  }

  updateStatus(value: ReportStatus | 'ALL'): void {
    this.status.set(value);
    this.load();
  }

  review(report: ProfileReport, status: ReportStatus, hideProfile = false): void {
    if (hideProfile) {
      this.dialog
        .openReason({
          title: 'Dar de baja publicación',
          message:
            'Se ocultará el perfil y sus anuncios del directorio público. El motivo será visible para el anunciante y quedará auditado; podrás restaurarlo desde Bajas.',
          label: 'Motivo de la baja (visible para el anunciante)',
          placeholder: 'Ej. Incumplimiento de las reglas de contenido',
          required: true,
          confirmText: 'Ocultar perfil',
        })
        .subscribe((reason) => {
          if (reason === undefined) {
            return;
          }
          this.sendReview(report, status, true, reason);
        });
      return;
    }
    this.sendReview(report, status, false);
  }

  private sendReview(
    report: ProfileReport,
    status: ReportStatus,
    hideProfile: boolean,
    note?: string,
  ): void {
    this.api.review(report.id, status, hideProfile, note).subscribe({
      next: () => {
        this.notification.success(
          hideProfile ? 'Reporte revisado y perfil ocultado.' : 'Reporte actualizado.',
        );
        this.load();
      },
      error: (error: unknown) => {
        console.error('Error reviewing report', error);
        this.notification.error('No se pudo actualizar el reporte.');
      },
    });
  }

  load(): void {
    this.loading.set(true);
    this.error.set(null);

    this.api.getReports(this.status()).subscribe({
      next: (reports) => {
        this.reports.set(reports);
        this.loading.set(false);
      },
      error: (error: unknown) => {
        console.error('Error loading reports', error);
        this.error.set('No se pudieron cargar los reportes.');
        this.loading.set(false);
      },
    });
  }

  statusLabel(status: ReportStatus | 'ALL'): string {
    switch (status) {
      case 'PENDING':
        return 'Pendiente';
      case 'REVIEWED':
        return 'Revisado';
      case 'DISMISSED':
        return 'Descartado';
      default:
        return 'Todos';
    }
  }

  ageLabel(minutes: number): string {
    const safe = Math.max(0, Math.round(minutes));
    if (safe < 1) {
      return 'menos de 1 min';
    }
    if (safe < 60) {
      return `${safe} min`;
    }
    if (safe < 1440) {
      return `${Math.floor(safe / 60)} h`;
    }
    return `${Math.floor(safe / 1440)} d`;
  }
}
