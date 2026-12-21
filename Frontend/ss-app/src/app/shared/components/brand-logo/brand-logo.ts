import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { SiteConfigService } from '@core/config/site-config.service';

@Component({
  selector: 'app-brand-logo',
  templateUrl: './brand-logo.html',
  styleUrl: './brand-logo.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    '[class.brand-logo--compact]': "variant() === 'compact'",
  },
})
export class BrandLogo {
  private readonly siteConfig = inject(SiteConfigService);

  readonly variant = input<'default' | 'compact'>('default');

  readonly brandName = computed(() => this.siteConfig.value('brand_name', ''));
  readonly logoUrl = computed(() => this.siteConfig.value('brand_logo_url', ''));
  readonly logoText = computed(() => this.siteConfig.value('brand_logo_text', ''));

  constructor() {
    this.siteConfig.ensureLoaded();
  }
}