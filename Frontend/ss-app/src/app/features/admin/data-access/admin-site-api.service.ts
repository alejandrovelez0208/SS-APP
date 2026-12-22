import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../../environments/environment';

export interface AdminLegalDocument {
  slug: string;
  title: string;
  body: string;
  version: string;
  active: boolean;
  updatedAt?: string;
}

export interface AdminAdTemplate {
  id: number;
  title: string;
  summary: string;
  description: string;
  sortOrder: number;
  active: boolean;
}

export interface AdminBoostOption {
  id: number;
  days: number;
  credits: number;
  label: string;
  sortOrder: number;
  active: boolean;
}

export interface AdminAppOption {
  id: number;
  groupCode: string;
  optionValue: string;
  label: string;
  description: string | null;
  imageUrl: string | null;
  icon: string | null;
  sortOrder: number;
  active: boolean;
}

export interface AdminPlan {
  code: string;
  name: string;
  priceCop: number;
  maxProfiles: number;
  includedBoosts: number;
  maxPhotos: number;
  analytics: boolean;
  audience?: string;
  features: string | null;
  benefits?: string[];
  featured?: boolean;
  ctaLabel?: string | null;
  ctaRoute?: string | null;
  active?: boolean;
}

export interface AdminPlanUpdate {
  name?: string;
  priceCop?: number;
  maxProfiles?: number;
  includedBoosts?: number;
  maxPhotos?: number;
  analytics?: boolean;
  audience?: string;
  active?: boolean;
  features?: string;
  featured?: boolean;
  ctaLabel?: string;
  ctaRoute?: string;
}

@Injectable({ providedIn: 'root' })
export class AdminSiteApiService {
  private readonly http = inject(HttpClient);
  private readonly siteUrl = `${environment.apiUrl}admin/site`;
  private readonly plansUrl = `${environment.apiUrl}admin/plans`;

  getSettings(): Observable<Record<string, string>> {
    return this.http.get<Record<string, string>>(`${this.siteUrl}/settings`);
  }

  updateSettings(settings: Record<string, string>): Observable<Record<string, string>> {
    return this.http.put<Record<string, string>>(`${this.siteUrl}/settings`, settings);
  }

  listLegal(): Observable<AdminLegalDocument[]> {
    return this.http.get<AdminLegalDocument[]>(`${this.siteUrl}/legal-documents`);
  }

  upsertLegal(slug: string, payload: { title: string; body: string; version: string; active: boolean }): Observable<AdminLegalDocument> {
    return this.http.put<AdminLegalDocument>(
      `${this.siteUrl}/legal-documents/${encodeURIComponent(slug)}`,
      payload,
    );
  }

  listTemplates(): Observable<AdminAdTemplate[]> {
    return this.http.get<AdminAdTemplate[]>(`${this.siteUrl}/ad-templates`);
  }

  createTemplate(payload: { title: string; summary: string; description: string; sortOrder: number; active: boolean }): Observable<AdminAdTemplate> {
    return this.http.post<AdminAdTemplate>(`${this.siteUrl}/ad-templates`, payload);
  }

  updateTemplate(id: number, payload: { title: string; summary: string; description: string; sortOrder: number; active: boolean }): Observable<AdminAdTemplate> {
    return this.http.put<AdminAdTemplate>(`${this.siteUrl}/ad-templates/${id}`, payload);
  }

  deleteTemplate(id: number): Observable<void> {
    return this.http.delete<void>(`${this.siteUrl}/ad-templates/${id}`);
  }

  listBoostOptions(): Observable<AdminBoostOption[]> {
    return this.http.get<AdminBoostOption[]>(`${this.siteUrl}/boost-options`);
  }

  createBoostOption(payload: { days: number; credits: number; label: string; sortOrder: number; active: boolean }): Observable<AdminBoostOption> {
    return this.http.post<AdminBoostOption>(`${this.siteUrl}/boost-options`, payload);
  }

  updateBoostOption(id: number, payload: { days: number; credits: number; label: string; sortOrder: number; active: boolean }): Observable<AdminBoostOption> {
    return this.http.put<AdminBoostOption>(`${this.siteUrl}/boost-options/${id}`, payload);
  }

  deleteBoostOption(id: number): Observable<void> {
    return this.http.delete<void>(`${this.siteUrl}/boost-options/${id}`);
  }

  listOptions(): Observable<AdminAppOption[]> {
    return this.http.get<AdminAppOption[]>(`${this.siteUrl}/options`);
  }

  createOption(payload: { groupCode: string; optionValue: string; label: string; description: string | null; imageUrl: string | null; icon: string | null; sortOrder: number; active: boolean }): Observable<AdminAppOption> {
    return this.http.post<AdminAppOption>(`${this.siteUrl}/options`, payload);
  }

  updateOption(id: number, payload: { groupCode: string; optionValue: string; label: string; description: string | null; imageUrl: string | null; icon: string | null; sortOrder: number; active: boolean }): Observable<AdminAppOption> {
    return this.http.put<AdminAppOption>(`${this.siteUrl}/options/${id}`, payload);
  }

  deleteOption(id: number): Observable<void> {
    return this.http.delete<void>(`${this.siteUrl}/options/${id}`);
  }

  listPlans(): Observable<AdminPlan[]> {
    return this.http.get<AdminPlan[]>(this.plansUrl);
  }

  updatePlan(code: string, payload: AdminPlanUpdate): Observable<AdminPlan> {
    return this.http.patch<AdminPlan>(`${this.plansUrl}/${encodeURIComponent(code)}`, payload);
  }
}
