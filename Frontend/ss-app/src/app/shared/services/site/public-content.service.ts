import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../../environments/environment';

export interface LegalDocument {
  slug: string;
  title: string;
  body: string;
  version: string;
  active: boolean;
  updatedAt: string;
}

@Injectable({ providedIn: 'root' })
export class PublicContentService {
  private readonly http = inject(HttpClient);

  getLegal(slug: string): Observable<LegalDocument> {
    return this.http.get<LegalDocument>(
      `${environment.apiUrl}public/legal/${encodeURIComponent(slug)}`,
    );
  }
}