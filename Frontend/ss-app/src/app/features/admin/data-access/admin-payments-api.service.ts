import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../../environments/environment';

export interface AdminPaymentOrder {
  id: number;
  accountId: number;
  accountEmail: string | null;
  credits: number;
  amountCop: number;
  status: 'PENDING' | 'APPROVED' | 'REJECTED' | string;
  method: string;
  note: string | null;
  orderType: 'CREDIT_PACK' | 'PLAN' | string;
  planCode: string | null;
  periodMonths: number;
  rejectionReason: string | null;
  createdAt: string;
  reviewedAt: string | null;
  reviewedBy: string | null;
  hasProof: boolean;
}

export interface AdminPlanOption {
  code: string;
  name: string;
  priceCop: number;
  active?: boolean;
}

@Injectable({ providedIn: 'root' })
export class AdminPaymentsApiService {
  private readonly http = inject(HttpClient);
  private readonly ordersUrl = `${environment.apiUrl}admin/payment-orders`;
  private readonly plansUrl = `${environment.apiUrl}admin/plans`;
  private readonly subscriptionsUrl = `${environment.apiUrl}admin/subscriptions`;

  listOrders(status: string = 'ALL'): Observable<AdminPaymentOrder[]> {
    const url = status === 'ALL' ? this.ordersUrl : `${this.ordersUrl}?status=${status}`;
    return this.http.get<AdminPaymentOrder[]>(url);
  }

  decide(
    id: number,
    approved: boolean,
    note?: string,
  ): Observable<AdminPaymentOrder> {
    return this.http.patch<AdminPaymentOrder>(`${this.ordersUrl}/${id}`, {
      approved,
      note,
    });
  }

  proof(id: number): Observable<Blob> {
    return this.http.get(`${this.ordersUrl}/${id}/proof`, { responseType: 'blob' });
  }

  listPlans(): Observable<AdminPlanOption[]> {
    return this.http.get<AdminPlanOption[]>(this.plansUrl);
  }

  assignPlan(accountId: number, planCode: string): Observable<unknown> {
    return this.http.put(`${this.subscriptionsUrl}/${accountId}`, {
      planCode,
      status: 'ACTIVE',
    });
  }
}
