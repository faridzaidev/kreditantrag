import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { CurrentUser, Role } from './models';

/**
 * Holds the Basic credentials in memory only: a page reload logs the user out, but nothing
 * readable by other scripts is left in browser storage.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private authorization: string | null = null;

  readonly user = signal<CurrentUser | null>(null);
  readonly isClerk = computed(() => this.hasRole('CLERK'));

  /** Sends the credentials explicitly; they are kept only if the backend accepts them. */
  login(username: string, password: string): Observable<CurrentUser> {
    const authorization = 'Basic ' + toBase64(`${username}:${password}`);
    return this.http
      .get<CurrentUser>('/api/v1/me', { headers: { Authorization: authorization } })
      .pipe(
        tap((user) => {
          this.authorization = authorization;
          this.user.set(user);
        }),
      );
  }

  logout(): void {
    this.authorization = null;
    this.user.set(null);
  }

  authorizationHeader(): string | null {
    return this.authorization;
  }

  private hasRole(role: Role): boolean {
    return this.user()?.roles.includes(role) ?? false;
  }
}

/** btoa() only accepts Latin-1, so encode as UTF-8 first. */
function toBase64(value: string): string {
  return btoa(String.fromCharCode(...new TextEncoder().encode(value)));
}
