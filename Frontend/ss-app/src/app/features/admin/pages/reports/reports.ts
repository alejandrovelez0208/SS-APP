import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatSelectModule } from '@angular/material/select';
import { RouterLink } from '@angular/router';
import { NotificationService } from '@shared/services/notification/notification.service';
import {
  AdminReportsApiService,
  ProfileReport,
  ReportStatus,
} from '../../data-access/admin-reports-api.service';

@Component({
  selector: 'app-admin-reports',
  imports: [DatePipe, MatButtonModule, MatIconModule, MatSelectModule, RouterLink],
  templateUrl: './reports.html',
  styleUrls: ['../../styles/admin-page.css', '../../styles/admin-material.css', './reports.css'],
})
export class AdminReports implements OnInit {
  private readonly api = inject(AdminReportsApiService);
  private readonly notification = inject(NotificationService);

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
    this.api.review(report.id, status, hideProfile).subscribe({
      next: () => {
        this.notification.success(
          hideProfile ? 'Report reviewed and profile hidden.' : 'Report updated.',
        );
        this.load();
      },
      error: (error: unknown) => {
        console.error('Error reviewing report', error);
        this.notification.error('Could not update the report.');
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
        this.error.set('Could not load reports.');
        this.loading.set(false);
      },
    });
  }
}
