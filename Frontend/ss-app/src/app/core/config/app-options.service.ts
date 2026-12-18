import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { environment } from '../../../environments/environment';

export interface AppOption {
  id: number;
  groupCode: string;
  optionValue: string;
  label: string;
  description: string | null;
  imageUrl: string | null;
  icon: string | null;
  sortOrder: number;
  active: boolean;
}

export type AppOptionGroups = Record<string, AppOption[]>;

@Injectable({ providedIn: 'root' })
export class AppOptionsService {
  private readonly http = inject(HttpClient);
  private readonly groupsState = signal<AppOptionGroups>({});

  load(): Observable<AppOptionGroups> {
    return this.http.get<AppOptionGroups>(`${environment.apiUrl}public/options`).pipe(
      tap((groups) => this.groupsState.set(groups ?? {})),
    );
  }

  setGroups(groups: AppOptionGroups): void {
    this.groupsState.set(groups ?? {});
  }

  optionsFor(groupCode: string): AppOption[] {
    return this.groupsState()[groupCode] ?? [];
  }
}