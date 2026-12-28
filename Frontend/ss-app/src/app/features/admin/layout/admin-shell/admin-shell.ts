import { BreakpointObserver } from '@angular/cdk/layout';
import { Component, OnInit, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatDrawer, MatSidenavModule } from '@angular/material/sidenav';
import { map } from 'rxjs';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { BrandLogo } from '@shared/components/brand-logo/brand-logo';
import { RoleBadge } from '../../components/role-badge/role-badge';
import { AccountRole } from '../../models/admin-account.model';
import { AdminAccountsStateService } from '../../data-access/admin-accounts.state.service';
import { AdminProfilesStateService } from '../../data-access/admin-profiles.state.service';
import { AdminListingsApiService } from '../../data-access/admin-listings-api.service';
import { AdminPaymentsApiService } from '../../data-access/admin-payments-api.service';
import { AuthSessionService } from '@core/auth/auth-session.service';
import { DialogService } from '@shared/services/dialog/dialog.service';

@Component({
  selector: 'app-admin-shell',
  imports: [
    BrandLogo,
    MatButtonModule,
    MatIconModule,
    MatSidenavModule,
    RoleBadge,
    RouterLink,
    RouterLinkActive,
    RouterOutlet,
  ],
  providers: [AdminAccountsStateService, AdminProfilesStateService],
  templateUrl: './admin-shell.html',
  styleUrl: './admin-shell.css',
})
export class AdminShell implements OnInit {
  private readonly authService = inject(AuthSessionService);
  private readonly dialogService = inject(DialogService);
  private readonly accountsService = inject(AdminAccountsStateService);
  private readonly listingsApi = inject(AdminListingsApiService);
  private readonly paymentsApi = inject(AdminPaymentsApiService);
  private readonly breakpointObserver = inject(BreakpointObserver);

  readonly pendingListings = signal(0);
  readonly pendingPayments = signal(0);

  readonly isMobile = toSignal(
    this.breakpointObserver.observe('(max-width: 1023px)').pipe(map((result) => result.matches)),
    { initialValue: false },
  );

  readonly isAdmin = toSignal(
    this.authService.currentUser$.pipe(map((user) => user?.role === 'ADMIN')),
    { initialValue: false },
  );

  readonly role = toSignal(
    this.authService.currentUser$.pipe(
      map((user) =>
        (user?.role === 'ADMIN'
          ? 'ADMIN'
          : user?.role === 'MODERATOR'
            ? 'MODERATOR'
            : 'USERS') as AccountRole,
      ),
    ),
    { initialValue: 'USERS' as AccountRole },
  );

  ngOnInit(): void {
    // Carga única compartida por Accounts y User Control.
    this.accountsService.loadOverview();
    this.listingsApi.pending().subscribe({
      next: (items) => this.pendingListings.set(items.length),
      error: () => this.pendingListings.set(0),
    });
    this.paymentsApi.listOrders('PENDING').subscribe({
      next: (items) => this.pendingPayments.set(items.length),
      error: () => this.pendingPayments.set(0),
    });
  }

  closeMenu(drawer: MatDrawer): void {
    if (this.isMobile()) {
      drawer.close();
    }
  }

  logout(): void {
    this.dialogService
      .openConfirmation(
        '¿Cerrar sesión?',
        '¿Seguro que deseas cerrar sesión?',
        'Cerrar sesión',
        'Cancelar',
        'warning',
      )
      .subscribe((confirmed) => {
        if (confirmed) {
          this.authService.logout();
        }
      });
  }
}
