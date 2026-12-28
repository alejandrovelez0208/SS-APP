import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { environment } from 'environments/environment';
import { Observable } from 'rxjs';

export interface CreditSummary {
  balance: number;
  updatedAt: string | null;
}

export interface CreditPack {
  id: number;
  credits: number;
  priceCop: number;
}

export interface PublicPlan {
  code: string;
  name: string;
  priceCop: number;
  maxProfiles: number;
  includedBoosts: number;
  maxPhotos: number;
  analytics: boolean;
  features: string | null;
  benefits?: string[];
  featured?: boolean;
  ctaLabel?: string | null;
  ctaRoute?: string | null;
  audience?: 'INDEPENDENT' | 'AGENCY' | string | null;
  active?: boolean;
}

export interface Boost {
  id: number;
  profileId: number;
  profileName: string | null;
  startsAt: string;
  endsAt: string;
  active: boolean;
  source: string;
}

export interface PaymentOrder {
  id: number;
  credits: number;
  amountCop: number;
  status: string;
  note: string | null;
  orderType?: 'CREDIT_PACK' | 'PLAN';
  planCode?: string | null;
  periodMonths?: number;
  rejectionReason?: string | null;
  createdAt: string;
  hasProof: boolean;
}

@Injectable({ providedIn: 'root' })
export class FinanceApiService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = environment.apiUrl;

  balance(): Observable<CreditSummary> {
    return this.http.get<CreditSummary>(`${this.apiUrl}credits/me`);
  }

  packs(): Observable<CreditPack[]> {
    return this.http.get<CreditPack[]>(`${this.apiUrl}public/credit-packs`);
  }

  plans(): Observable<PublicPlan[]> {
    return this.http.get<PublicPlan[]>(`${this.apiUrl}public/plans`);
  }

  myBoosts(): Observable<Boost[]> {
    return this.http.get<Boost[]>(`${this.apiUrl}panel/boosts/me`);
  }

  purchase(profileId: number, days: number): Observable<Boost> {
    return this.http.post<Boost>(`${this.apiUrl}panel/boosts`, { profileId, days });
  }

  myOrders(): Observable<PaymentOrder[]> {
    return this.http.get<PaymentOrder[]>(`${this.apiUrl}credits/orders/me`);
  }

  createOrder(packId: number, file: File, note?: string): Observable<PaymentOrder> {
    const form = new FormData();
    form.append('packId', String(packId));
    form.append('file', file);
    if (note?.trim()) {
      form.append('note', note.trim());
    }
    return this.http.post<PaymentOrder>(`${this.apiUrl}credits/orders`, form);
  }

  createPlanOrder(
    planCode: string,
    periodMonths: number,
    file: File,
    note?: string,
  ): Observable<PaymentOrder> {
    const form = new FormData();
    form.append('planCode', planCode);
    form.append('periodMonths', String(periodMonths));
    form.append('file', file);
    if (note?.trim()) {
      form.append('note', note.trim());
    }
    return this.http.post<PaymentOrder>(`${this.apiUrl}credits/orders/plan`, form);
  }
}
