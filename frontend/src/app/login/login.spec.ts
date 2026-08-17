import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { authInterceptor } from '../core/auth.interceptor';
import { AuthService } from '../core/auth.service';
import { Login } from './login';

describe('Login', () => {
  let fixture: ComponentFixture<Login>;
  let http: HttpTestingController;
  let auth: AuthService;

  beforeEach(async () => {
    TestBed.configureTestingModule({
      imports: [Login],
      providers: [provideHttpClient(withInterceptors([authInterceptor])), provideHttpClientTesting()],
    });
    fixture = TestBed.createComponent(Login);
    http = TestBed.inject(HttpTestingController);
    auth = TestBed.inject(AuthService);
    await fixture.whenStable();
  });

  afterEach(() => http.verify());

  function submit(username: string, password: string): void {
    const element = fixture.nativeElement as HTMLElement;
    const usernameInput = element.querySelector<HTMLInputElement>('#username')!;
    const passwordInput = element.querySelector<HTMLInputElement>('#password')!;
    usernameInput.value = username;
    usernameInput.dispatchEvent(new Event('input'));
    passwordInput.value = password;
    passwordInput.dispatchEvent(new Event('input'));
    element.querySelector('form')!.dispatchEvent(new Event('submit'));
  }

  it('checks the credentials against /api/v1/me and keeps them for later requests', async () => {
    submit('clerk', 'demo');

    const request = http.expectOne('/api/v1/me');
    expect(request.request.headers.get('Authorization')).toBe('Basic ' + btoa('clerk:demo'));
    request.flush({ username: 'clerk', roles: ['CLERK'] });

    expect(auth.user()).toEqual({ username: 'clerk', roles: ['CLERK'] });
    expect(auth.authorizationHeader()).toBe('Basic ' + btoa('clerk:demo'));
  });

  it('shows an error and stays logged out when the credentials are wrong', async () => {
    submit('clerk', 'wrong');

    http
      .expectOne('/api/v1/me')
      .flush({ status: 401, code: 'UNAUTHENTICATED' }, { status: 401, statusText: 'Unauthorized' });
    await fixture.whenStable();

    expect(auth.user()).toBeNull();
    expect(auth.authorizationHeader()).toBeNull();
    expect((fixture.nativeElement as HTMLElement).querySelector('[role="alert"]')?.textContent).toContain(
      'Benutzername oder Passwort ist falsch.',
    );
  });

  it('never writes the credentials to browser storage', () => {
    submit('clerk', 'demo');
    http.expectOne('/api/v1/me').flush({ username: 'clerk', roles: ['CLERK'] });

    expect(localStorage.length).toBe(0);
    expect(sessionStorage.length).toBe(0);
  });

  it('does not send a request when fields are empty', async () => {
    submit('', '');
    await fixture.whenStable();

    http.expectNone('/api/v1/me');
    expect((fixture.nativeElement as HTMLElement).querySelectorAll('.field-error').length).toBe(2);
  });
});
