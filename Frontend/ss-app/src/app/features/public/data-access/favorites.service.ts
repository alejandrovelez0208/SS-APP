import { Injectable, signal } from '@angular/core';

const STORAGE_KEY = 'ss.favorites';

@Injectable({ providedIn: 'root' })
export class FavoritesService {
  private readonly ids = signal<Set<string>>(this.read());

  readonly favorites = this.ids.asReadonly();

  isFavorite(id: string): boolean {
    return this.ids().has(id);
  }

  toggle(id: string): boolean {
    const next = new Set(this.ids());
    const active = !next.has(id);

    if (active) {
      next.add(id);
    } else {
      next.delete(id);
    }

    this.ids.set(next);
    this.persist(next);
    return active;
  }

  private read(): Set<string> {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      const parsed = raw ? JSON.parse(raw) : [];
      return new Set(Array.isArray(parsed) ? parsed.map(String) : []);
    } catch {
      return new Set();
    }
  }

  private persist(ids: Set<string>): void {
    if (typeof localStorage === 'undefined') {
      return;
    }
    localStorage.setItem(STORAGE_KEY, JSON.stringify([...ids]));
  }
}
