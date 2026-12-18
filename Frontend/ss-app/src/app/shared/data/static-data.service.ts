import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { map, Observable } from 'rxjs';
import { InternationalCodePhone, Nationality } from '../models/escort.model';
import { environment } from '../../../environments/environment';

interface NationalitiesResponse {
  data?: {
    objects?: Nationality[];
  };
}

@Injectable({
  providedIn: 'root',
})
export class StaticDataService {
  private http = inject(HttpClient);

  getNationalities(): Observable<Nationality[]> {
    return this.http.get<NationalitiesResponse>(`${environment.apiUrl}public/reference/nationalities`).pipe(
      map(data => data?.data?.objects ?? [])
    );
  }

  getInternationalCodes(): Observable<InternationalCodePhone[]> {
    return this.http
      .get<InternationalCodePhone | InternationalCodePhone[]>(`${environment.apiUrl}public/reference/phone-codes`)
      .pipe(map(data => (Array.isArray(data) ? data : [data])));
  }
}
