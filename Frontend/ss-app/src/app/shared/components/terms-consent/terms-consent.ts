import { Component, afterNextRender, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { RouterLink } from '@angular/router';

const TERMS_VERSION = '2026-12-04';

@Component({
  selector: 'app-terms-consent',
  imports: [MatButtonModule, RouterLink],
  templateUrl: './terms-consent.html',
  styleUrl: './terms-consent.css',
})
export class TermsConsent {
  readonly accepted = signal(false);

  constructor() {
    afterNextRender(() => {
      if (
        typeof localStorage !== 'undefined' &&
        localStorage.getItem('ss.termsVersion') === TERMS_VERSION
      ) {
        this.accepted.set(true);
      }
    });
  }

  accept(): void {
    if (typeof localStorage !== 'undefined') {
      localStorage.setItem('ss.termsVersion', TERMS_VERSION);
    }
    this.accepted.set(true);
  }
}
