import { Injectable } from '@angular/core';

const ACCESS_TOKEN_KEY = 'ss.accessToken';
const REFRESH_TOKEN_KEY = 'ss.refreshToken';

function readStorage(key: string): string | null {
  return typeof localStorage === 'undefined' ? null : localStorage.getItem(key);
}

function writeStorage(key: string, value: string | null): void {
  if (typeof localStorage === 'undefined') {
    return;
  }
  if (value) {
    localStorage.setItem(key, value);
  } else {
    localStorage.removeItem(key);
  }
}

@Injectable({ providedIn: 'root' })
export class AuthTokenStore {
  private accessToken: string | null = readStorage(ACCESS_TOKEN_KEY);
  private refreshTokenValue: string | null = readStorage(REFRESH_TOKEN_KEY);

  constructor() {
    writeStorage('authToken', null);
  }

  getAccess(): string | null {
    return this.accessToken;
  }

  getRefresh(): string | null {
    return this.refreshTokenValue;
  }

  setTokens(accessToken: string | null, refreshToken: string | null): void {
    this.accessToken = accessToken;
    this.refreshTokenValue = refreshToken;

    this.persist(ACCESS_TOKEN_KEY, accessToken);
    this.persist(REFRESH_TOKEN_KEY, refreshToken);
  }

  clear(): void {
    this.accessToken = null;
    this.refreshTokenValue = null;
    this.persist(ACCESS_TOKEN_KEY, null);
    this.persist(REFRESH_TOKEN_KEY, null);
  }

  private persist(key: string, value: string | null): void {
    writeStorage(key, value);
  }
}
