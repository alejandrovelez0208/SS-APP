import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { environment } from 'environments/environment';
import { Observable } from 'rxjs';
import { PageResponse } from '@shared/models/page.model';
import {
  AccountPageQuery,
  DirectoryUserDto,
  UserDetailDto,
  UserOverview,
} from '../models/admin-account.model';

/**
 * Lectura/escritura del directorio de usuarios del panel admin.
 * Compartido por Accounts y User Control.
 */
@Injectable({
  providedIn: 'root',
})
export class AdminDirectoryApiService {
  private readonly http = inject(HttpClient);

  private readonly apiUrl = `${environment.apiUrl}users`;

  getAllUsers(): Observable<DirectoryUserDto[]> {
    return this.http.get<DirectoryUserDto[]>(`${this.apiUrl}/get-all`);
  }

  getUsersPage(query: AccountPageQuery): Observable<PageResponse<DirectoryUserDto>> {
    let params = new HttpParams().set('page', query.page).set('size', query.size);

    const search = query.search.trim();
    if (search) {
      params = params.set('search', search);
    }
    if (query.status !== 'ALL') {
      params = params.set('enabled', query.status === 'ACTIVE');
    }
    if (query.role !== 'ALL') {
      params = params.set('role', query.role === 'ADMIN' ? 'ADMIN' : 'USER');
    }

    return this.http.get<PageResponse<DirectoryUserDto>>(`${this.apiUrl}/page`, { params });
  }

  getOverview(): Observable<UserOverview> {
    return this.http.get<UserOverview>(`${this.apiUrl}/overview`);
  }

  getUserById(id: string): Observable<UserDetailDto> {
    return this.http.get<UserDetailDto>(`${this.apiUrl}/${id}`);
  }

  updateStatus(id: string, enabled: boolean): Observable<DirectoryUserDto> {
    return this.http.patch<DirectoryUserDto>(`${this.apiUrl}/${id}/status`, { enabled });
  }
}
