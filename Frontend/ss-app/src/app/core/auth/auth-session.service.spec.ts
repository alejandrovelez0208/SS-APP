import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { of } from 'rxjs';
import { AuthApiService } from './auth-api.service';
import { AuthSessionService } from './auth-session.service';
import { AuthTokenStore } from './auth-token.store';

const loginUser = {
  email: 'user@test.com',
  fullName: 'Test User',
  role: 'USER' as const,
  accountId: 7,
  profileId: 1,
  profileComplete: true,
  emailVerified: true,
  accountType: 'INDEPENDENT' as const,
  token: 'access-token',
  refreshToken: 'refresh-token',
};

describe('AuthSessionService', () => {
  let service: AuthSessionService;
  let tokenStore: AuthTokenStore;
  let navigate: ReturnType<typeof vi.fn>;
  let logoutApi: ReturnType<typeof vi.fn>;
  let loginApi: ReturnType<typeof vi.fn>;
  let routerUrl: string;

  beforeEach(() => {
    localStorage.clear();
    navigate = vi.fn();
    logoutApi = vi.fn(() => of(undefined));
    loginApi = vi.fn(() => of(loginUser));
    routerUrl = '/profiles';

    TestBed.configureTestingModule({
      providers: [
        {
          provide: AuthApiService,
          useValue: { logout: logoutApi, login: loginApi },
        },
        {
          provide: Router,
          useValue: {
            navigate,
            get url() {
              return routerUrl;
            },
          },
        },
      ],
    });
    service = TestBed.inject(AuthSessionService);
    tokenStore = TestBed.inject(AuthTokenStore);
  });

  afterEach(() => {
    localStorage.clear();
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  it('login reinicia la actividad antes de emitir el usuario', () => {
    localStorage.setItem('ss.session.lastActivity', String(Date.now() - 2 * 60 * 60 * 1000));
    let activityAtEmit: number | null = null;
    const subscription = service.currentUser$.subscribe((user) => {
      if (user) {
        const raw = localStorage.getItem('ss.session.lastActivity');
        activityAtEmit = raw === null ? null : Number(raw);
      }
    });

    service.login({ email: loginUser.email, password: 'secret' }).subscribe();
    subscription.unsubscribe();

    expect(activityAtEmit).not.toBeNull();
    expect(activityAtEmit!).toBeGreaterThan(Date.now() - 5000);
    expect(service.getCurrentUser()?.email).toBe(loginUser.email);
    expect(tokenStore.getAccess()).toBe('access-token');
  });

  it('initializeAuth sin sesión limpia una actividad antigua', async () => {
    localStorage.setItem('ss.session.lastActivity', String(Date.now() - 2 * 60 * 60 * 1000));

    await service.initializeAuth();

    expect(localStorage.getItem('ss.session.lastActivity')).toBeNull();
  });

  it('logout explícito limpia la sesión y navega al login', () => {
    tokenStore.setTokens('access', 'refresh');
    localStorage.setItem('ss.session.lastActivity', String(Date.now()));

    service.logout();

    expect(tokenStore.getAccess()).toBeNull();
    expect(tokenStore.getRefresh()).toBeNull();
    expect(localStorage.getItem('ss.session.lastActivity')).toBeNull();
    expect(navigate).toHaveBeenCalledWith(['/login']);
  });

  it('forceLogout en ruta pública limpia la sesión sin navegar', () => {
    routerUrl = '/medellin/el-poblado';
    tokenStore.setTokens('access', 'refresh');
    localStorage.setItem('ss.session.lastActivity', String(Date.now()));

    service.forceLogout();

    expect(tokenStore.getAccess()).toBeNull();
    expect(tokenStore.getRefresh()).toBeNull();
    expect(localStorage.getItem('ss.session.lastActivity')).toBeNull();
    expect(service.getCurrentUser()).toBeNull();
    expect(navigate).not.toHaveBeenCalled();
  });

  it('forceLogout en ruta protegida limpia la sesión y navega al login', () => {
    routerUrl = '/panel/anuncios';
    tokenStore.setTokens('access', 'refresh');

    service.forceLogout();

    expect(tokenStore.getAccess()).toBeNull();
    expect(tokenStore.getRefresh()).toBeNull();
    expect(navigate).toHaveBeenCalledWith(['/login']);
  });

  it('forceLogout en ruta de admin navega al login', () => {
    routerUrl = '/admin/users';
    tokenStore.setTokens('access', 'refresh');

    service.forceLogout();

    expect(navigate).toHaveBeenCalledWith(['/login']);
  });

  it('logout limpia los borradores locales de la cuenta actual', () => {
    service.login({ email: loginUser.email, password: 'secret' }).subscribe();
    localStorage.setItem('ss.adDraft.7.1.5', '{"payload":{"title":"Mío"}}');
    localStorage.setItem('ss.adDraft.8.1.5', '{"payload":{"title":"Ajeno"}}');

    service.logout();

    expect(localStorage.getItem('ss.adDraft.7.1.5')).toBeNull();
    expect(localStorage.getItem('ss.adDraft.8.1.5')).not.toBeNull();
  });

  it('forceLogout limpia los borradores locales de la cuenta actual', () => {
    service.login({ email: loginUser.email, password: 'secret' }).subscribe();
    routerUrl = '/medellin/el-poblado';
    localStorage.setItem('ss.adDraft.7.1.5', '{"payload":{"title":"Mío"}}');

    service.forceLogout();

    expect(localStorage.getItem('ss.adDraft.7.1.5')).toBeNull();
    expect(service.getCurrentUser()).toBeNull();
  });
});
