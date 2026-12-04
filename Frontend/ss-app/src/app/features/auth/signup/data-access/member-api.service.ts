import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { environment } from 'environments/environment';
import { Observable } from 'rxjs';

export interface MemberProfile {
  email: string;
  userName: string;
  identity: string | null;
  preference: string | null;
  avatarUrl: string | null;
}

@Injectable({ providedIn: 'root' })
export class MemberApiService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}members`;

  getMe(): Observable<MemberProfile> {
    return this.http.get<MemberProfile>(`${this.apiUrl}/me`);
  }

  uploadAvatar(file: File): Observable<MemberProfile> {
    const data = new FormData();
    data.append('file', file);
    return this.http.post<MemberProfile>(`${this.apiUrl}/me/avatar`, data);
  }
}
