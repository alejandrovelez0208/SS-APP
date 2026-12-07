import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatSelectModule } from '@angular/material/select';
import { MatTableModule } from '@angular/material/table';
import {
  AdminAuditApiService,
  ModerationAudit,
} from '../../data-access/admin-audit-api.service';

@Component({
  selector: 'app-admin-audit',
  imports: [
    DatePipe,
    MatButtonModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatPaginatorModule,
    MatSelectModule,
    MatTableModule,
  ],
  templateUrl: './audit.html',
  styleUrls: ['../../styles/admin-page.css', '../../styles/admin-material.css', './audit.css'],
})
export class AdminAudit implements OnInit {
  private readonly api = inject(AdminAuditApiService);

  readonly pageSize = 20;
  readonly displayedColumns = ['createdAt', 'actorEmail', 'action', 'target', 'details'];
  readonly rows = signal<ModerationAudit[]>([]);
  readonly total = signal(0);
  readonly loading = signal(false);
  readonly error = signal<string | null>(null);
  readonly pageIndex = signal(0);
  readonly action = signal('ALL');
  readonly targetType = signal('ALL');
  readonly actor = signal('');
  readonly actions = ['ALL', 'PROFILE_STATUS', 'PROFILE_VERIFICATION', 'PHOTO_MODERATION', 'REPORT_REVIEW'];
  readonly targetTypes = ['ALL', 'PROFILE', 'PHOTO', 'REPORT'];

  ngOnInit(): void {
    this.load();
  }

  updatePage(event: PageEvent): void {
    this.pageIndex.set(event.pageIndex);
    this.load();
  }

  updateAction(value: string): void {
    this.action.set(value);
    this.pageIndex.set(0);
    this.load();
  }

  updateTargetType(value: string): void {
    this.targetType.set(value);
    this.pageIndex.set(0);
    this.load();
  }

  updateActor(event: Event): void {
    this.actor.set((event.target as HTMLInputElement).value);
    this.pageIndex.set(0);
    this.load();
  }

  retry(): void {
    this.load();
  }

  private load(): void {
    this.loading.set(true);
    this.error.set(null);

    this.api
      .getPage(this.pageIndex(), this.pageSize, this.action(), this.targetType(), this.actor())
      .subscribe({
        next: (page) => {
          this.rows.set(page.content);
          this.total.set(page.totalElements);
          this.loading.set(false);
        },
        error: (error: unknown) => {
          console.error('Error loading moderation audit', error);
          this.error.set('Could not load the audit log.');
          this.loading.set(false);
        },
      });
  }
}
