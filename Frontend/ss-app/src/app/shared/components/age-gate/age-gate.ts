import { Component, afterNextRender, computed, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { SiteConfigService } from '@core/config/site-config.service';

@Component({
  selector: 'app-age-gate',
  imports: [MatButtonModule],
  templateUrl: './age-gate.html',
  styleUrl: './age-gate.css',
})
export class AgeGate {
  private readonly siteConfig = inject(SiteConfigService);

  readonly minimumAge = computed(() => String(this.siteConfig.number('minimum_age', 0)));
  readonly leaveUrl = computed(() => this.siteConfig.value('age_gate_leave_url', ''));
  readonly confirmed = signal(false);

  constructor() {
    afterNextRender(() => {
      if (typeof localStorage === 'undefined') {
        return;
      }
      const stored = localStorage.getItem('ss.ageConfirmed');
      if (stored === 'true' || stored === this.minimumAge()) {
        this.confirmed.set(true);
      }
    });
  }

  confirm(): void {
    if (typeof localStorage !== 'undefined') {
      localStorage.setItem('ss.ageConfirmed', 'true');
    }
    this.confirmed.set(true);
  }

  leave(): void {
    const url = this.leaveUrl();
    if (url && typeof window !== 'undefined') {
      window.location.href = url;
    }
  }
}