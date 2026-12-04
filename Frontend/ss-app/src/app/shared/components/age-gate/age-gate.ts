import { Component, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';

@Component({
  selector: 'app-age-gate',
  imports: [MatButtonModule],
  templateUrl: './age-gate.html',
  styleUrl: './age-gate.css',
})
export class AgeGate {
  readonly confirmed = signal(localStorage.getItem('ss.ageConfirmed') === 'true');

  confirm(): void {
    localStorage.setItem('ss.ageConfirmed', 'true');
    this.confirmed.set(true);
  }

  leave(): void {
    window.location.href = 'https://www.google.com';
  }
}
