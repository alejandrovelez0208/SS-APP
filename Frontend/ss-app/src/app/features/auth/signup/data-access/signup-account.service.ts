import { Injectable, inject } from '@angular/core';
import { FormGroup } from '@angular/forms';
import { Observable, catchError, of, switchMap, tap } from 'rxjs';
import { AuthApiService } from '@core/auth/auth-api.service';
import { AuthSessionService } from '@core/auth/auth-session.service';
import { AccountType } from '@core/auth/auth.models';
import { SiteConfigService } from '@core/config/site-config.service';
import { ProfileApiService, ProfileUpdatePayload } from '@shared/services/profiles/profile-api.service';
import { MemberApiService } from './member-api.service';
import { CatalogKey, SignupCatalogStateService } from './signup-catalog-state.service';

const SIGNUP_ACCOUNT_TYPE: Record<string, AccountType> = {
  independent: 'INDEPENDENT',
  escort: 'INDEPENDENT',
  agency: 'AGENCY',
  member: 'MEMBER',
};

/**
 * Crea la cuenta en el paso de credenciales y guarda el perfil de forma
 * progresiva. El usuario no ve el proceso: al pulsar "next" se persiste en
 * segundo plano y el flujo continúa.
 */
@Injectable({ providedIn: 'root' })
export class SignupAccountService {
  private readonly authApi = inject(AuthApiService);
  private readonly profileApi = inject(ProfileApiService);
  private readonly memberApi = inject(MemberApiService);
  private readonly session = inject(AuthSessionService);
  private readonly siteConfig = inject(SiteConfigService);
  private readonly catalogs = inject(SignupCatalogStateService);

  register(form: FormGroup, accountType: string): Observable<unknown> {
    if (this.session.getProfileId()) {
      return of(null);
    }

    const value = form.getRawValue();

    return this.authApi
      .signup({
        userName: value.userName,
        email: value.email?.trim().toLowerCase(),
        password: value.password,
        accountType: SIGNUP_ACCOUNT_TYPE[accountType] ?? 'INDEPENDENT',
        termsAccepted: value.termsAccepted === true,
      })
      .pipe(tap((response) => this.session.handleAuthSuccess(response)));
  }

  registerMember(form: FormGroup, avatarFile: File | null): Observable<unknown> {
    const value = form.getRawValue();

    return this.authApi
      .signup({
        userName: value.userName,
        email: value.email?.trim().toLowerCase(),
        password: value.password,
        accountType: 'MEMBER' satisfies AccountType,
        identity: value.identity,
        preference: value.preferences,
        termsAccepted: value.termsAccepted === true,
      })
      .pipe(
        tap((response) => this.session.handleAuthSuccess(response)),
        switchMap(() =>
          avatarFile
            ? this.memberApi.uploadAvatar(avatarFile).pipe(catchError(() => of(null)))
            : of(null),
        ),
      );
  }

  saveProgress(form: FormGroup): Observable<unknown> {
    if (!this.session.getProfileId()) {
      return of(null);
    }

    return this.profileApi.updateMe(this.buildPayload(form));
  }

  complete(form: FormGroup): Observable<unknown> {
    if (!this.session.getProfileId()) {
      return of(null);
    }

    return this.profileApi
      .updateMe(this.buildPayload(form))
      .pipe(switchMap(() => this.profileApi.completeMe()));
  }

  buildPayload(form: FormGroup): ProfileUpdatePayload {
    const value = form.getRawValue();
    const payload: ProfileUpdatePayload = {};

    // Registro minimo (RF-42): solo alias y fecha de nacimiento. El resto de
    // datos de la persona se completan en el panel ("Mi perfil").
    if (form.contains('nameCompanion')) {
      const name = value.nameCompanion?.trim();
      if (name) {
        payload.profileName = name;
      }
    }
    if (form.contains('birthDate') && value.birthDate) {
      payload.birthDate = value.birthDate;
    }

    // Compatibilidad con formularios que aun traigan los campos extendidos.
    if (form.contains('gender') && value.gender) {
      payload.gender = value.gender;
    }
    if (form.contains('hairColor') && value.hairColor) {
      payload.hairColor = value.hairColor;
    }
    if (form.contains('heightCm') && value.heightCm != null) {
      payload.heightCm = value.heightCm;
    }
    if (form.contains('weight') && value.weight != null) {
      payload.weightKg = value.weight;
    }
    if (form.contains('orientation') && value.orientation) {
      payload.orientation = value.orientation;
    }
    if (form.contains('nationality')) {
      const nationality = this.countryName(value.nationality);
      if (nationality) {
        payload.nationality = nationality;
      }
    }
    const defaultCountry = this.siteConfig.value('default_country', '');
    if (defaultCountry && !payload.country) {
      payload.country = defaultCountry;
    }
    if (form.contains('interCodePhone') && value.interCodePhone) {
      payload.phoneCountryCode = value.interCodePhone;
    }
    if (form.contains('phone') && value.phone) {
      payload.phoneNumber = value.phone;
    }
    if (form.contains('website') && value.website) {
      payload.website = value.website;
    }
    if (form.contains('applications')) {
      payload.channelIds = this.selectedIds(form, 'applications', 'channels');
    }

    return payload;
  }

  private countryName(nationality: unknown): string | undefined {
    if (!nationality) {
      return undefined;
    }
    if (typeof nationality === 'string') {
      return nationality;
    }

    const names = (nationality as { names?: { common?: string } }).names;
    return names?.common;
  }

  private selectedIds(form: FormGroup, groupName: string, catalogKey: CatalogKey): number[] {
    const group = form.get(groupName);
    if (!(group instanceof FormGroup)) {
      return [];
    }

    const ids: number[] = [];
    this.catalogs.getFormulaMap(catalogKey).forEach((formula, code) => {
      if (group.get(formula)?.value === true) {
        ids.push(code);
      }
    });

    return ids;
  }
}
