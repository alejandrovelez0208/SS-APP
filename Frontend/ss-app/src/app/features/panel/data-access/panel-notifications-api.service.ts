import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from 'environments/environment';

export interface UserNotification {
  id: number;
  type: string;
  title: string;
  message: string | null;
  reason: string | null;
  entityType: string | null;
  entityId: number | null;
  actionUrl: string | null;
  createdAt: string;
  readAt: string | null;
}

@Injectable({ providedIn: 'root' })
export class PanelNotificationsApiService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}panel/notifications`;

  unread(): Observable<{ notifications: UserNotification[] }> {
    return this.http.get<{ notifications: UserNotification[] }>(this.url);
  }

  markRead(id: number): Observable<void> {
    return this.http.post<void>(`${this.url}/${id}/read`, {});
  }
}
