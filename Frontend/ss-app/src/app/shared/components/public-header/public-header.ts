import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { SiteConfigService } from '@core/config/site-config.service';
import { BrandLogo } from '@shared/components/brand-logo/brand-logo';

@Component({
  selector: 'app-public-header',
  imports: [BrandLogo, RouterLink],
  templateUrl: './public-header.html',
  styleUrl: './public-header.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PublicHeader {
  private readonly siteConfig = inject(SiteConfigService);

  readonly brandLabel = computed(() => `${this.siteConfig.value('brand_name', '')} inicio`);
}
