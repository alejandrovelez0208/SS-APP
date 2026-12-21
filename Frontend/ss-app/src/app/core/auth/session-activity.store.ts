import { Injectable } from '@angular/core';

export const SESSION_ACTIVITY_KEY = 'ss.session.lastActivity';

/**
 * Persiste el último instante de actividad de la sesión.
 *
 * Se comparte entre pestañas mediante localStorage, pero queda encapsulado
 * para que login, logout e inactividad usen la misma fuente de verdad.
 */
@Injectable({ providedIn: 'root' })
export class SessionActivityStore {
  read(): number | null {
    if (typeof localStorage === 'undefined') {
      return null;
    }
    const raw = localStorage.getItem(SESSION_ACTIVITY_KEY);
    if (!raw) {
      return null;
    }
    const value = Number(raw);
    return Number.isFinite(value) ? value : null;
  }

  markNow(): void {
    this.write(Date.now());
  }

  write(value: number): void {
    if (typeof localStorage === 'undefined') {
      return;
    }
    localStorage.setItem(SESSION_ACTIVITY_KEY, String(value));
  }

  clear(): void {
    if (typeof localStorage === 'undefined') {
      return;
    }
    localStorage.removeItem(SESSION_ACTIVITY_KEY);
  }
}
