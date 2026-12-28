import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { environment } from 'environments/environment';
import { Observable } from 'rxjs';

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
  indexable?: boolean;
}

@Injectable({ providedIn: 'root' })
export class ZoneApiService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}public/zones`;

  getZones(): Observable<Zone[]> {
    return this.http.get<Zone[]>(this.apiUrl);
  }
}
