import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { environment } from 'environments/environment';
import { Observable } from 'rxjs';
import { AdminPhotoModerationDto, AdminVideoModerationDto } from '../models/admin-profile.dto';
import { ModerationState } from '../models/admin-profile.model';

@Injectable({
  providedIn: 'root',
})
export class AdminPhotosApiService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}admin/photos`;

  getPending(): Observable<AdminPhotoModerationDto[]> {
    const params = new HttpParams().set('status', 'PENDING');
    return this.http.get<AdminPhotoModerationDto[]>(this.apiUrl, { params });
  }

  updateModeration(
    id: string,
    status: ModerationState,
    reason?: string,
  ): Observable<AdminPhotoModerationDto> {
    return this.http.patch<AdminPhotoModerationDto>(
      `${this.apiUrl}/${id}/moderation`,
      { status, reason },
    );
  }

  getPendingVideos(): Observable<AdminVideoModerationDto[]> {
    return this.http.get<AdminVideoModerationDto[]>(`${environment.apiUrl}admin/videos`, {
      params: new HttpParams().set('status', 'PENDING'),
    });
  }

  updateVideoModeration(
    id: string,
    status: ModerationState,
    reason?: string,
  ): Observable<AdminVideoModerationDto> {
    return this.http.patch<AdminVideoModerationDto>(
      `${environment.apiUrl}admin/videos/${id}/moderation`,
      { status, reason },
    );
  }
}
