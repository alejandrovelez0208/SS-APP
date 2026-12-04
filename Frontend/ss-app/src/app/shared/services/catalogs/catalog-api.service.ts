import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../../environments/environment';
import {
  Catalog,
  CatalogPageQuery,
  CatalogType,
  CreateCatalogRequest,
  MessageResponse,
} from '@shared/models/catalog.model';
import { PageResponse } from '@shared/models/page.model';

/**
 * Única puerta de entrada HTTP para catálogos.
 */
@Injectable({
  providedIn: 'root',
})
export class CatalogApiService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}catalogs`;

  searchByType(type: CatalogType): Observable<Catalog[]> {
    return this.http.get<Catalog[]>(this.apiUrl, { params: { type, active: true } });
  }

  getAll(): Observable<Catalog[]> {
    return this.http.get<Catalog[]>(this.apiUrl);
  }

  getPage(query: CatalogPageQuery): Observable<PageResponse<Catalog>> {
    let params = new HttpParams().set('page', query.page).set('size', query.size);

    const search = query.search.trim();
    if (search) {
      params = params.set('search', search);
    }
    if (query.type !== 'ALL') {
      params = params.set('type', query.type);
    }
    if (query.active !== 'ALL') {
      params = params.set('active', query.active === 'ACTIVE');
    }

    return this.http.get<PageResponse<Catalog>>(`${this.apiUrl}/page`, { params });
  }

  create(payload: CreateCatalogRequest): Observable<Catalog> {
    return this.http.post<Catalog>(this.apiUrl, payload);
  }

  updateStatus(id: number, active: boolean): Observable<Catalog> {
    return this.http.patch<Catalog>(`${this.apiUrl}/${id}/status`, { active });
  }

  deleteItem(id: number): Observable<MessageResponse> {
    return this.http.delete<MessageResponse>(`${this.apiUrl}/${id}/delete`);
  }
}
