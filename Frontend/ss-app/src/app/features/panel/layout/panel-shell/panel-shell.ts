import { BreakpointObserver } from '@angular/cdk/layout';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatDrawer, MatSidenavModule } from '@angular/material/sidenav';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { map } from 'rxjs';
import { DialogService } from '@shared/services/dialog/dialog.service';
import { NotificationService } from '@shared/services/notification/notification.service';
import { BrandLogo } from '@shared/components/brand-logo/brand-logo';
import { AuthSessionService } from '@core/auth/auth-session.service';
import { AuthApiService } from '@core/auth/auth-api.service';
import { SiteConfigService } from '@core/config/site-config.service';
import { navFor } from '../../constants/panel-nav.config';
import { ProfileStateService } from '../../data-access/profile-state.service';
import { PanelNotificationsApiService, UserNotification } from '../../data-access/panel-notifications-api.service';
import { AccountType } from '../../models/profile.model';

@Component({
  selector: 'app-panel-shell',
  imports: [
    BrandLogo,
    MatButtonModule,
    MatIconModule,
    MatSidenavModule,
    RouterLink,
    RouterLinkActive,
    RouterOutlet,
  ],
  templateUrl: './panel-shell.html',
  styleUrl: './panel-shell.css',
})
export class PanelShell implements OnInit {
  private readonly state = inject(ProfileStateService);
  private readonly authService = inject(AuthSessionService);
  private readonly authApi = inject(AuthApiService);
  private readonly dialogService = inject(DialogService);
  private readonly notification = inject(NotificationService);
  private readonly siteConfig = inject(SiteConfigService);
  private readonly breakpointObserver = inject(BreakpointObserver);
  private readonly notificationsApi = inject(PanelNotificationsApiService);
  readonly moderationNotices = signal<UserNotification[]>([]);

  readonly account = this.state.account;
  readonly isAgency = this.state.isAgency;
  readonly navItems = computed(() => navFor(this.state.accountType()));
  readonly user = toSignal(this.authService.currentUser$, {
    initialValue: this.authService.getCurrentUser(),
  });
  readonly needsEmailVerification = computed(
    () => this.user() !== null && !this.user()?.emailVerified,
  );
  readonly incompleteProfile = computed(() => {
    const profile = this.state.selectedProfile();
    return this.user() !== null && profile !== null && !profile.complete ? profile : null;
  });
  readonly needsProfile = computed(() => this.incompleteProfile() !== null);
  readonly profileNoticeRoute = computed(() => {
    const profile = this.incompleteProfile();
    return profile ? ['/panel', 'profiles', profile.id] : ['/panel', 'profiles'];
  });

  readonly accountTypeLabel = computed(() => {
    switch (this.state.accountType()) {
      case AccountType.AGENCY:
        return 'Agencia';
      case AccountType.INDEPENDENT:
        return 'Independiente';
      default:
        return 'Cuenta';
    }
  });

  readonly supportUrl = computed(() => {
    const digits = this.siteConfig.value('support_whatsapp').replace(/\D/g, '');
    if (!digits) {
      return '';
    }
    const brand = this.siteConfig.value('brand_name', 'SweetScort');
    const text = encodeURIComponent(`Hola, necesito ayuda con mi cuenta en ${brand}.`);
    return `https://wa.me/${digits}?text=${text}`;
  });

  readonly isMobile = toSignal(
    this.breakpointObserver.observe('(max-width: 1023px)').pipe(map((result) => result.matches)),
    { initialValue: false },
  );

  ngOnInit(): void {
    void this.state.load();
    this.showProfileNotice();
    this.notificationsApi.unread().subscribe({
      next: (response) => this.moderationNotices.set(response.notifications ?? []),
      error: () => this.moderationNotices.set([]),
    });
  }

  dismissModerationNotice(notification: UserNotification): void {
    this.notificationsApi.markRead(notification.id).subscribe({
      next: () => this.moderationNotices.update((items) => items.filter((item) => item.id !== notification.id)),
      error: () => this.moderationNotices.update((items) => items.filter((item) => item.id !== notification.id)),
    });
  }

  private showProfileNotice(): void {
    const user = this.authService.getCurrentUser();
    if (!user) {
      return;
    }

    const incomplete = !user.profileComplete;
    const unverified = !user.emailVerified;
    if (!incomplete && !unverified) {
      return;
    }

    const message = incomplete
      ? 'Tu perfil está desactualizado. Complétalo para que los clientes puedan encontrarte.'
      : 'Tu correo no está verificado. Verifícalo para publicar tu perfil.';

    this.dialogService.openNotice('Aviso de perfil', message).subscribe();
  }

  closeMenu(drawer: MatDrawer): void {
    if (this.isMobile()) {
      drawer.close();
    }
  }

  resendVerification(): void {
    const email = this.user()?.email;
    if (!email) {
      return;
    }

    this.authApi.resendVerificationEmail(email).subscribe({
      next: () => this.notification.success('Correo de verificación enviado. Revisa tu bandeja de entrada.'),
      error: () => this.notification.error('No se pudo enviar el correo de verificación.'),
    });
  }

  logout(): void {
    this.dialogService
      .openConfirmation(
        '¿Cerrar sesión?',
        '¿Seguro que quieres cerrar sesión?',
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
