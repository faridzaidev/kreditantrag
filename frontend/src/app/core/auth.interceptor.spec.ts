import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { authInterceptor } from './auth.interceptor';
import { AuthService } from './auth.service';

describe('authInterceptor', () => {
  let http: HttpClient;
  let httpTesting: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(withInterceptors([authInterceptor])), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpClient);
    httpTesting = TestBed.inject(HttpTestingController);

    TestBed.inject(AuthService).login('approver', 'demo').subscribe();
    httpTesting.expectOne('/api/v1/me').flush({ username: 'approver', roles: ['APPROVER'] });
  });

  afterEach(() => httpTesting.verify());

  it('adds the credentials to requests to our own API', () => {
    http.get('/api/v1/loan-applications').subscribe();

    const request = httpTesting.expectOne('/api/v1/loan-applications');
    expect(request.request.headers.get('Authorization')).toBe('Basic ' + btoa('approver:demo'));
  });

  it('does not send the credentials to other hosts', () => {
    http.get('https://example.org/api/v1/anything').subscribe();

    const request = httpTesting.expectOne('https://example.org/api/v1/anything');
    expect(request.request.headers.has('Authorization')).toBe(false);
  });
});
