import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { environment } from 'environments/environment';
import { Observable } from 'rxjs';
import { PageResponse } from '@shared/models/page.model';

export interface ModerationAudit {
  id: number;
  actorEmail: string;
  action: string;
  targetType: string;
  targetId: string | null;
  details: string | null;
  createdAt: string;
}

@Injectable({ providedIn: 'root' })
export class AdminAuditApiService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}admin/audit`;

  getPage(page: number, size: number, action = 'ALL', targetType = 'ALL', actor = ''): Observable<PageResponse<ModerationAudit>> {
    let params = new HttpParams().set('page', page).set('size', size);
    if (action !== 'ALL') {
      params = params.set('action', action);
    }
    if (targetType !== 'ALL') {
      params = params.set('targetType', targetType);
    }
    if (actor.trim()) {
      params = params.set('actor', actor.trim());
    }
    return this.http.get<PageResponse<ModerationAudit>>(this.apiUrl, { params });
  }
}
