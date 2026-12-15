import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { environment } from 'environments/environment';
import { Observable, shareReplay } from 'rxjs';

export interface Zone {
  id: number;
  slug: string;
  name: string;
  city: string;
  citySlug: string;
  seoTitle: string | null;
  seoDescription: string | null;
  introText: string | null;
  profileCount: number;
}

@Injectable({ providedIn: 'root' })
export class ZoneApiService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}public/zones`;
  private cache$?: Observable<Zone[]>;

  getZones(): Observable<Zone[]> {
    this.cache$ ??= this.http.get<Zone[]>(this.apiUrl).pipe(shareReplay(1));
    return this.cache$;
  }
}
