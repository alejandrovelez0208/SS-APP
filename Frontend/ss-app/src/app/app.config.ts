import {
  ApplicationConfig,
  inject,
  provideAppInitializer,
  provideBrowserGlobalErrorListeners,
} from '@angular/core';
import { provideRouter } from '@angular/router';
import { provideHttpClient, withFetch, withInterceptors } from '@angular/common/http';
import { catchError, firstValueFrom, of } from 'rxjs';

import { routes } from './app.routes';
import { authInterceptor } from '@core/interceptors/auth.interceptor';
import { serverApiInterceptor } from '@core/interceptors/server-api.interceptor';
import { AuthSessionService } from '@core/auth/auth-session.service';
import { SiteConfigService } from '@core/config/site-config.service';
import { AppOptionsService } from '@core/config/app-options.service';
import { provideClientHydration, withEventReplay } from '@angular/platform-browser';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes),
    provideHttpClient(withFetch(), withInterceptors([authInterceptor, serverApiInterceptor])),
    provideAppInitializer(() => inject(AuthSessionService).initializeAuth()),
    provideAppInitializer(() => {
      const siteConfig = inject(SiteConfigService);
      const options = inject(AppOptionsService);
      return Promise.all([
        firstValueFrom(siteConfig.load().pipe(catchError(() => of(null)))),
        firstValueFrom(options.load().pipe(catchError(() => of(null)))),
      ]).then(() => undefined);
    }),
    provideClientHydration(withEventReplay()),
  ],
};
