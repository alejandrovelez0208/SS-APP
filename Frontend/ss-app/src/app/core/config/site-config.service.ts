import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, finalize, tap } from 'rxjs';
import { environment } from '../../../environments/environment';

export interface BoostOption {
  id?: number;
  days: number;
  credits: number;
  label: string;
  sortOrder?: number;
  active?: boolean;
}

export interface SiteConfigPayload {
  settings: Record<string, string>;
  boostOptions: BoostOption[];
}

@Injectable({ providedIn: 'root' })
export class SiteConfigService {
  private readonly http = inject(HttpClient);
  private readonly payloadState = signal<SiteConfigPayload>({ settings: {}, boostOptions: [] });
  private loaded = false;
  private loading = false;

  readonly settings = computed(() => this.payloadState().settings);
  readonly boostOptions = computed(() => this.payloadState().boostOptions);

  load(): Observable<SiteConfigPayload> {
    this.loading = true;
    return this.http.get<SiteConfigPayload>(`${environment.apiUrl}public/site-config`).pipe(
      tap((payload) => {
        this.payloadState.set({
          settings: payload?.settings ?? {},
          boostOptions: payload?.boostOptions ?? [],
        });
        this.loaded = true;
      }),
      finalize(() => {
        this.loading = false;
      }),
    );
  }

  /**
   * Reintenta cargar la configuración si el primer intento falló (por ejemplo,
   * porque el backend aún estaba arrancando o no estaba disponible).
   */
  ensureLoaded(): void {
    if (this.loaded || this.loading) {
      return;
    }
    this.load().subscribe({
      next: () => undefined,
      error: () => {
        if (typeof window !== 'undefined') {
          window.setTimeout(() => this.ensureLoaded(), 3000);
        }
      },
    });
  }

  setPayload(payload: SiteConfigPayload): void {
    this.payloadState.set({
      settings: payload?.settings ?? {},
      boostOptions: payload?.boostOptions ?? [],
    });
    this.loaded = true;
  }

  value(key: string, fallback = ''): string {
    const value = this.payloadState().settings[key];
    return value === undefined || value === null ? fallback : value;
  }

  number(key: string, fallback = 0): number {
    const raw = this.value(key, '');
    if (!raw.trim()) {
      return fallback;
    }
    const parsed = Number(raw);
    return Number.isFinite(parsed) ? parsed : fallback;
  }

  bool(key: string, fallback = false): boolean {
    const raw = this.value(key, '');
    if (!raw.trim()) {
      return fallback;
    }
    return raw.trim().toLowerCase() === 'true';
  }
}
