import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { environment } from 'environments/environment';
import { Observable } from 'rxjs';

export interface Plan {
  code: string;
  name: string;
  monthlyPriceCop: number;
  maxProfiles: number;
  includedBoosts: number;
}

export interface Subscription {
  planCode: string;
  planName: string;
  status: string;
  monthlyPriceCop: number;
  maxProfiles: number;
  includedBoosts: number;
  analytics: boolean;
  startsAt: string;
  endsAt: string | null;
}

@Injectable({ providedIn: 'root' })
export class SubscriptionApiService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}subscriptions`;

  getPlans(): Observable<Plan[]> {
    return this.http.get<Plan[]>(`${this.apiUrl}/plans`);
  }

  getMySubscription(): Observable<Subscription> {
    return this.http.get<Subscription>(`${this.apiUrl}/me`);
  }
}
