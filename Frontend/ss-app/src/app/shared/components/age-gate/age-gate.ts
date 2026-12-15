import { Component, afterNextRender, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';

@Component({
  selector: 'app-age-gate',
  imports: [MatButtonModule],
  templateUrl: './age-gate.html',
  styleUrl: './age-gate.css',
})
export class AgeGate {
  readonly confirmed = signal(false);

  constructor() {
    afterNextRender(() => {
      if (typeof localStorage !== 'undefined' && localStorage.getItem('ss.ageConfirmed') === 'true') {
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
    if (typeof window !== 'undefined') {
      window.location.href = 'https://www.google.com';
    }
  }
}
