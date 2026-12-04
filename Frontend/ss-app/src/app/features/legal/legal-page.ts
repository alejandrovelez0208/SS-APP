import { Component, inject } from '@angular/core';
import { ActivatedRoute } from '@angular/router';

@Component({
  selector: 'app-legal-page',
  template: `
    <article class="legal-page">
      <h1>{{ title }}</h1>
      <p>{{ body }}</p>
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
        margin-bottom: 16px;
      }
      p {
        color: var(--gray);
        line-height: 1.8;
      }
    `,
  ],
})
export class LegalPage {
  private readonly route = inject(ActivatedRoute);
  readonly title = this.route.snapshot.data['title'] ?? 'Legal';
  readonly body = this.route.snapshot.data['body'] ?? 'Legal information pending.';
}
