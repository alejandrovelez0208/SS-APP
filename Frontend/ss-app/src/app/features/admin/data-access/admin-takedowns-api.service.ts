import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from 'environments/environment';

export interface AdminTakedown {
  id: number;
  entityType: string;
  entityId: number;
  accountId: number | null;
  action: string;
  previousStatus: string | null;
  snapshotJson: string | null;
  internalNote: string | null;
  userReason: string | null;
  actor: string | null;
  createdAt: string;
  restoredAt: string | null;
  restoredBy: string | null;
}

@Injectable({ providedIn: 'root' })
export class AdminTakedownsApiService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}admin/takedowns`;
  list(): Observable<AdminTakedown[]> {
    return this.http.get<AdminTakedown[]>(this.url);
  }
  restore(id: number): Observable<AdminTakedown> {
    return this.http.post<AdminTakedown>(`${this.url}/${id}/restore`, {});
  }
}
