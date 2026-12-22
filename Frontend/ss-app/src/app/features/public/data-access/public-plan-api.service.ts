import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { environment } from 'environments/environment';
import { Observable } from 'rxjs';

export interface PublicPlan {
  code: string;
  name: string;
  priceCop: number;
  maxProfiles: number;
  includedBoosts: number;
  maxPhotos: number;
  analytics: boolean;
  features: string | null;
  benefits?: string[];
  featured?: boolean;
  ctaLabel?: string | null;
  ctaRoute?: string | null;
  audience?: 'INDEPENDENT' | 'AGENCY' | string | null;
}

@Injectable({ providedIn: 'root' })
export class PublicPlanApiService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}public/plans`;

  list(accountType?: string): Observable<PublicPlan[]> {
    let params = new HttpParams();
    if (accountType) {
      params = params.set('accountType', accountType);
    }
    return this.http.get<PublicPlan[]>(this.apiUrl, { params });
  }
}