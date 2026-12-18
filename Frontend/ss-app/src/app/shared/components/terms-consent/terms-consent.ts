import { Component, afterNextRender, computed, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { RouterLink } from '@angular/router';
import { SiteConfigService } from '@core/config/site-config.service';

@Component({
  selector: 'app-terms-consent',
  imports: [MatButtonModule, RouterLink],
  templateUrl: './terms-consent.html',
  styleUrl: './terms-consent.css',
})
export class TermsConsent {
  private readonly siteConfig = inject(SiteConfigService);

  readonly termsVersion = computed(() => this.siteConfig.value('terms_version', ''));
  readonly accepted = signal(false);

  constructor() {
    afterNextRender(() => {
      const version = this.termsVersion();
      if (
        version &&
        typeof localStorage !== 'undefined' &&
        localStorage.getItem('ss.termsVersion') === version
      ) {
        this.accepted.set(true);
      }
    });
  }

  accept(): void {
    const version = this.termsVersion();
    if (version && typeof localStorage !== 'undefined') {
      localStorage.setItem('ss.termsVersion', version);
    }
    this.accepted.set(true);
  }
}