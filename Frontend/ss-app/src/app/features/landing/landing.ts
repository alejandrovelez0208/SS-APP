import { Component, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatToolbarModule } from '@angular/material/toolbar';
import { Router } from '@angular/router';
import { BrandLogo } from '@shared/components/brand-logo/brand-logo';

@Component({
  selector: 'app-landing',
  imports: [BrandLogo, MatButtonModule, MatToolbarModule],
  templateUrl: './landing.html',
  styleUrl: './landing.css',
})
export class Landing {
  readonly ageConfirmed = signal(localStorage.getItem('ss.ageConfirmed') === 'true');

  constructor(private readonly router: Router) {}

  browse(): void {
    this.router.navigate(['/profiles']);
  }

  login(): void {
    this.router.navigate(['/login']);
  }

  confirmAge(): void {
    localStorage.setItem('ss.ageConfirmed', 'true');
    this.ageConfirmed.set(true);
  }

  leaveSite(): void {
    window.location.href = 'https://www.google.com';
  }
}
