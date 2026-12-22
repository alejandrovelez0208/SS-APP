import { Injectable, inject } from '@angular/core';
import { BehaviorSubject, Observable, tap } from 'rxjs';
import { Router } from '@angular/router';
import { AuthApiService } from './auth-api.service';
import { AuthTokenStore } from './auth-token.store';
import { SessionActivityStore } from './session-activity.store';
import { AuthUser } from './auth.models';
import { clearLocalDraftsForAccount } from '@shared/utils/ad-draft-storage';

@Injectable({
  providedIn: 'root',
})
export class AuthSessionService {
  private readonly authApi = inject(AuthApiService);
  private readonly router = inject(Router);
  private readonly tokenStore = inject(AuthTokenStore);
  private readonly sessionActivity = inject(SessionActivityStore);

  private readonly currentUserSubject = new BehaviorSubject<AuthUser | null>(null);
  readonly currentUser$ = this.currentUserSubject.asObservable();

  initializeAuth(): Promise<void> {
    return new Promise((resolve) => {
      if (!this.isLoggedIn()) {
        this.sessionActivity.clear();
        this.handleAuthSuccess(null);
        resolve();
        return;
      }

      this.authApi.getCurrentUser<AuthUser>().subscribe({
        next: (user) => {
          this.handleAuthSuccess(user);
          resolve();
        },
        error: () => {
          this.clearSession();
          resolve();
        },
      });
    });
  }

  getToken(): string | null {
    return this.tokenStore.getAccess();
  }

  getRefreshToken(): string | null {
    return this.tokenStore.getRefresh();
  }

  isLoggedIn(): boolean {
    return !!(this.getToken() || this.getRefreshToken());
  }

  setCurrentUser(user: AuthUser | null): void {
    this.currentUserSubject.next(user);
  }

  handleAuthSuccess(authData: AuthUser | null): void {
    if (authData?.token || authData?.refreshToken) {
      this.tokenStore.setTokens(authData.token ?? null, authData.refreshToken ?? null);
    }
    this.setCurrentUser(authData);
  }

  getCurrentUser(): AuthUser | null {
    return this.currentUserSubject.value;
  }

  getProfileId(): number | null {
    return this.getCurrentUser()?.profileId ?? null;
  }

  /** Refresca el usuario de sesión (por ejemplo, tras completar el perfil). */
  refreshCurrentUser(): void {
    if (!this.isLoggedIn()) {
      return;
    }
    this.authApi.getCurrentUser<AuthUser>().subscribe({
      next: (user) => {
        const current = this.getCurrentUser();
        this.setCurrentUser({
          ...current,
          ...user,
          token: current?.token ?? this.getToken(),
          refreshToken: current?.refreshToken ?? this.getRefreshToken(),
        });
      },
      error: () => undefined,
    });
  }

  isProfileComplete(): boolean {
    return this.getCurrentUser()?.profileComplete === true;
  }

  isEmailVerified(): boolean {
    return this.getCurrentUser()?.emailVerified === true;
  }

  isAdmin(): boolean {
    return this.getCurrentUser()?.role === 'ADMIN';
  }

  isModerator(): boolean {
    return this.getCurrentUser()?.role === 'MODERATOR';
  }

  isStaff(): boolean {
    return this.isAdmin() || this.isModerator();
  }

  redirectBasedOnRole(): void {
    if (this.getCurrentUser()?.accountType === 'MEMBER') {
      this.router.navigate(['/profiles']);
      return;
    }

    if (this.isAdmin()) {
      this.router.navigate(['/admin']);
    } else {
      this.router.navigate(['/panel/overview']);
    }
  }

  login(loginData: unknown): Observable<AuthUser> {
    return this.authApi.login(loginData).pipe(
      tap((response) => {
        // Un login explícito inicia una sesión nueva: la actividad debe
        // marcarse antes de emitir el usuario para que IdleTimeoutService no
        // interprete una actividad antigua como inactividad y cierre la sesión.
        this.sessionActivity.markNow();
        this.handleAuthSuccess(response);
      }),
    );
  }

  logout(): void {
    this.revokeAndClear();
    this.router.navigate(['/login']);
  }

  /**
   * Logout local forzado (inactividad, refresh inválido).
   *
   * Solo redirige al login si el usuario está en una ruta protegida. En rutas
   * públicas (catálogo, detalle, legales...) la sesión vencida se limpia en
   * silencio para no interrumpir la navegación anónima.
   */
  forceLogout(): void {
    this.revokeAndClear();
    if (this.isProtectedRoute()) {
      this.router.navigate(['/login']);
    }
  }

  /**
   * Finaliza un signup correcto: invalida la sesión temporal usada para
   * completar el perfil y envía al login para verificar el email.
   */
  finishSignup(): void {
    const refreshToken = this.getRefreshToken();

    if (refreshToken) {
      this.authApi.logout(refreshToken).subscribe({ error: () => undefined });
    }

    this.clearSession();
    this.router.navigate(['/login'], { queryParams: { verify: 'sent' } });
  }

  private revokeAndClear(): void {
    const refreshToken = this.getRefreshToken();

    if (refreshToken) {
      this.authApi.logout(refreshToken).subscribe({ error: () => undefined });
    }

    this.clearSession();
  }

  private isProtectedRoute(): boolean {
    const url = this.router.url ?? '';
    return /^\/(panel|admin|preview)(\/|$|\?|#)/.test(url);
  }

  private clearSession(): void {
    const user = this.getCurrentUser();
    clearLocalDraftsForAccount(user?.accountId ?? user?.email ?? null);
    this.tokenStore.clear();
    this.sessionActivity.clear();
    this.currentUserSubject.next(null);
  }
}
