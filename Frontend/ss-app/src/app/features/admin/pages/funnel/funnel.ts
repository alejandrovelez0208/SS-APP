import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { AdminOpsApiService, FunnelOverview } from '../../data-access/admin-ops-api.service';

@Component({
  selector: 'app-admin-funnel',
  imports: [FormsModule, MatButtonModule],
  templateUrl: './funnel.html',
  styleUrls: ['../../styles/admin-page.css', '../../styles/admin-material.css', './funnel.css'],
})
export class AdminFunnel implements OnInit {
  private readonly api = inject(AdminOpsApiService);
  readonly data = signal<FunnelOverview | null>(null);
  readonly loading = signal(false);
  readonly days = signal('30');
  readonly accountType = signal('');
  readonly zone = signal('');

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    const parsedDays = Number(this.days());
    this.api
      .funnel(Number.isFinite(parsedDays) && parsedDays > 0 ? parsedDays : null, this.accountType(), this.zone())
      .subscribe({
        next: (data) => {
          this.data.set(data);
          this.loading.set(false);
        },
        error: () => this.loading.set(false),
      });
  }

  percent(value: number | null): string {
    return value == null ? '-' : `${Math.round(value * 1000) / 10}%`;
  }
}
