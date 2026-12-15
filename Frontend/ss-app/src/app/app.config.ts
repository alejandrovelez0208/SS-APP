import {
  ApplicationConfig,
  inject,
  provideAppInitializer,
  provideBrowserGlobalErrorListeners,
} from '@angular/core';
import { provideRouter } from '@angular/router';
import { provideHttpClient, withFetch, withInterceptors } from '@angular/common/http';

import { routes } from './app.routes';
import { authInterceptor } from '@core/interceptors/auth.interceptor';
import { serverApiInterceptor } from '@core/interceptors/server-api.interceptor';
import { AuthSessionService } from '@core/auth/auth-session.service';
import { provideClientHydration, withEventReplay } from '@angular/platform-browser';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes),
    provideHttpClient(withFetch(), withInterceptors([authInterceptor, serverApiInterceptor])),
    provideAppInitializer(() => inject(AuthSessionService).initializeAuth()),
    provideClientHydration(withEventReplay()),
  ],
};
