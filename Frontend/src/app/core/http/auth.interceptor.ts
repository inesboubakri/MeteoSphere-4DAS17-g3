import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, from, switchMap, throwError } from 'rxjs';
import { AuthService } from '../auth/auth.service';
import { API_URL } from './api';
import { ErrorService } from './error.service';

/** Ajoute le token Keycloak aux requêtes vers le Gateway et signale les erreurs. */
export const authInterceptor: HttpInterceptorFn = (request, next) => {
  if (!request.url.startsWith(API_URL)) {
    return next(request);
  }
  const auth = inject(AuthService);
  const errors = inject(ErrorService);
  return from(auth.token()).pipe(
    switchMap((token) => next(token ? request.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : request)),
    catchError((error: HttpErrorResponse) => {
      // Une lecture sans résultat (404) n'est pas une erreur à afficher.
      if (request.method !== 'GET' || error.status !== 404) errors.show(error);
      return throwError(() => error);
    }),
  );
};
