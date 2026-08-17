import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { App } from './app';
import { authInterceptor } from './core/auth.interceptor';
import { AuthService } from './core/auth.service';
import { CurrentUser } from './core/models';

describe('App', () => {
  let fixture: ComponentFixture<App>;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [App],
      providers: [provideHttpClient(withInterceptors([authInterceptor])), provideHttpClientTesting()],
    });
    fixture = TestBed.createComponent(App);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  async function loginAs(user: CurrentUser): Promise<void> {
    TestBed.inject(AuthService).login(user.username, 'demo').subscribe();
    http.expectOne('/api/v1/me').flush(user);
    await fixture.whenStable();
    http
      .expectOne((request) => request.url === '/api/v1/loan-applications')
      .flush({ content: [], page: 0, size: 10, totalElements: 0, totalPages: 0 });
    await fixture.whenStable();
  }

  function element(): HTMLElement {
    return fixture.nativeElement as HTMLElement;
  }

  it('shows the login form when nobody is logged in', async () => {
    await fixture.whenStable();

    expect(element().querySelector('app-login')).not.toBeNull();
    expect(element().querySelector('app-loan-application-list')).toBeNull();
  });

  it('lets clerks create applications', async () => {
    await loginAs({ username: 'clerk', roles: ['CLERK'] });

    expect(element().querySelector('button.new')?.textContent).toContain('Neuer Antrag');
    expect(element().querySelector('[role="status"]')?.textContent).toContain('Keine Anträge gefunden.');
  });

  it('does not offer creating applications to approvers', async () => {
    await loginAs({ username: 'approver', roles: ['APPROVER'] });

    expect(element().querySelector('button.new')).toBeNull();
  });
});
