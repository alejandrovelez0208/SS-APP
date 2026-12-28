import { DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { Title } from '@angular/platform-browser';
import { ActivatedRoute } from '@angular/router';
import { PublicContentService } from '@shared/services/site/public-content.service';
import { SiteConfigService } from '@core/config/site-config.service';

@Component({
  selector: 'app-legal-page',
  imports: [DatePipe],
  template: `
    <article class="legal-page">
      @if (loading()) {
        <p>Cargando…</p>
      } @else if (error()) {
        <p>{{ error() }}</p>
      } @else if (document(); as doc) {
        <h1>{{ doc.title }}</h1>
        <p class="legal-meta">
          Versión {{ doc.version }}
          @if (doc.updatedAt) {
            · Última actualización: {{ doc.updatedAt | date: 'dd/MM/yyyy' }}
          }
        </p>
        @for (block of blocks(); track $index) {
          @if (block.startsWith('## ')) {
            <h2>{{ block.slice(3) }}</h2>
          } @else {
            <p>{{ block }}</p>
          }
        }
      }
    </article>
  `,
  styles: [
    `
      .legal-page {
        max-width: 860px;
        margin: 0 auto;
        padding: 48px 24px;
        color: var(--text);
      }
      h1 {
        margin-bottom: 8px;
      }
      .legal-meta {
        margin: 0 0 24px;
        color: var(--gold);
        font-size: 13px;
      }
      h2 {
        margin: 28px 0 8px;
        font-size: 20px;
      }
      p {
        color: var(--gray);
        line-height: 1.8;
        white-space: pre-line;
      }
    `,
  ],
})
export class LegalPage implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly content = inject(PublicContentService);
  private readonly title = inject(Title);
  private readonly siteConfig = inject(SiteConfigService);

  readonly loading = signal(true);
  readonly error = signal<string | null>(null);
  readonly document = signal<import('@shared/services/site/public-content.service').LegalDocument | null>(null);

  readonly blocks = computed(() =>
    (this.document()?.body ?? '')
      .split(/\n{2,}/)
      .map((block) => block.trim())
      .filter(Boolean),
  );

  ngOnInit(): void {
    const slug = (this.route.snapshot.data['slug'] as string | undefined) ?? 'terms';
    this.loading.set(true);
    this.error.set(null);
    this.content.getLegal(slug).subscribe({
      next: (doc) => {
        this.document.set(doc);
        this.title.setTitle(`${doc.title} | ${this.siteConfig.value('brand_name', '')}`);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('No se pudo cargar el contenido.');
        this.loading.set(false);
      },
    });
  }
}
