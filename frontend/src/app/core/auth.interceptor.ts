import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { AuthService } from './auth.service';

/** Adds the credentials to requests to our own API only, never to other hosts. */
export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const authorization = inject(AuthService).authorizationHeader();
  if (!authorization || !request.url.startsWith('/api/') || request.headers.has('Authorization')) {
    return next(request);
  }
  return next(request.clone({ setHeaders: { Authorization: authorization } }));
};
