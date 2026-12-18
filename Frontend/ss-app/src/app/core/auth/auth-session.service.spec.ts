import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { of } from 'rxjs';
import { AuthApiService } from './auth-api.service';
import { AuthSessionService } from './auth-session.service';
import { AuthTokenStore } from './auth-token.store';

describe('AuthSessionService', () => {
  let service: AuthSessionService;
  let tokenStore: AuthTokenStore;
  let navigate: ReturnType<typeof vi.fn>;
  let logoutApi: ReturnType<typeof vi.fn>;
  let routerUrl: string;

  beforeEach(() => {
    navigate = vi.fn();
    logoutApi = vi.fn(() => of(undefined));
    routerUrl = '/profiles';

    TestBed.configureTestingModule({
      providers: [
        {
          provide: AuthApiService,
          useValue: { logout: logoutApi },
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

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  it('logout explícito limpia la sesión y navega al login', () => {
    tokenStore.setTokens('access', 'refresh');

    service.logout();

    expect(tokenStore.getAccess()).toBeNull();
    expect(tokenStore.getRefresh()).toBeNull();
    expect(navigate).toHaveBeenCalledWith(['/login']);
  });

  it('forceLogout en ruta pública limpia la sesión sin navegar', () => {
    routerUrl = '/medellin/el-poblado';
    tokenStore.setTokens('access', 'refresh');

    service.forceLogout();

    expect(tokenStore.getAccess()).toBeNull();
    expect(tokenStore.getRefresh()).toBeNull();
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
});
