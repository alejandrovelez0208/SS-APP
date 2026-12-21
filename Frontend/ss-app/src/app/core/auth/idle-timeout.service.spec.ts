import { TestBed } from '@angular/core/testing';
import { MatDialog } from '@angular/material/dialog';
import { Router } from '@angular/router';
import { of } from 'rxjs';
import { AuthApiService } from './auth-api.service';
import { AuthSessionService } from './auth-session.service';
import { AuthTokenStore } from './auth-token.store';
import { IdleTimeoutService } from './idle-timeout.service';

describe('IdleTimeoutService', () => {
  let service: IdleTimeoutService;
  let session: AuthSessionService;
  let tokenStore: AuthTokenStore;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        {
          provide: AuthApiService,
          useValue: { logout: () => of(undefined) },
        },
        {
          provide: Router,
          useValue: {
            navigate: vi.fn(),
            url: '/panel/overview',
          },
        },
        {
          provide: MatDialog,
          useValue: { open: vi.fn() },
        },
      ],
    });
    service = TestBed.inject(IdleTimeoutService);
    session = TestBed.inject(AuthSessionService);
    tokenStore = TestBed.inject(AuthTokenStore);
  });

  afterEach(() => {
    service.stop();
    localStorage.clear();
  });

  it('expira una sesión recargada con actividad antigua y limpia la marca', () => {
    tokenStore.setTokens('access', 'refresh');
    localStorage.setItem('ss.session.lastActivity', String(Date.now() - 31 * 60 * 1000));
    const forceLogout = vi.spyOn(session, 'forceLogout');

    service.start();

    expect(forceLogout).toHaveBeenCalledTimes(1);
    expect(localStorage.getItem('ss.session.lastActivity')).toBeNull();
  });

  it('inicia sesión sin actividad previa guardando la hora actual', () => {
    service.start();

    const stored = Number(localStorage.getItem('ss.session.lastActivity'));
    expect(Number.isFinite(stored)).toBe(true);
    expect(stored).toBeGreaterThan(Date.now() - 5000);
  });
});
