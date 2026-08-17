import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { LoanApplication, WorkflowAction } from '../core/models';
import { LoanApplicationDetail } from './loan-application-detail';

const BASE = '/api/v1/loan-applications/a1';

function application(overrides: Partial<LoanApplication> = {}): LoanApplication {
  return {
    id: 'a1',
    applicationNumber: 'KA-2026-000001',
    applicantName: 'Max Mustermann',
    amount: 250000,
    termMonths: 240,
    purpose: 'REAL_ESTATE',
    status: 'IN_REVIEW',
    createdBy: 'clerk',
    createdAt: '2026-03-01T10:00:00Z',
    updatedAt: '2026-03-02T10:00:00Z',
    version: 2,
    allowedActions: [],
    editable: false,
    ...overrides,
  };
}

describe('LoanApplicationDetail', () => {
  let fixture: ComponentFixture<LoanApplicationDetail>;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [LoanApplicationDetail],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    fixture = TestBed.createComponent(LoanApplicationDetail);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  async function load(loaded: LoanApplication): Promise<void> {
    fixture.componentRef.setInput('id', loaded.id);
    await fixture.whenStable();
    http.expectOne(BASE).flush(loaded);
    http.expectOne(`${BASE}/history`).flush([]);
    await fixture.whenStable();
  }

  function buttonLabels(): string[] {
    const buttons = (fixture.nativeElement as HTMLElement).querySelectorAll('[aria-label="Aktionen"] button');
    return Array.from(buttons, (button) => button.textContent!.trim());
  }

  function clickButton(label: string): void {
    const buttons = (fixture.nativeElement as HTMLElement).querySelectorAll<HTMLButtonElement>('button');
    Array.from(buttons)
      .find((button) => button.textContent!.trim() === label)!
      .click();
  }

  it('shows one button per allowed action', async () => {
    await load(application({ allowedActions: ['APPROVE', 'REJECT'] }));

    expect(buttonLabels()).toEqual(['Genehmigen', 'Ablehnen']);
  });

  it('shows no action buttons when the server allows none, e.g. for the creator under the four-eyes rule', async () => {
    await load(application({ allowedActions: [] }));

    expect(buttonLabels()).toEqual([]);
  });

  it('offers editing only when the server says the application is editable', async () => {
    await load(application({ status: 'DRAFT', allowedActions: ['SUBMIT'], editable: true }));

    expect(buttonLabels()).toEqual(['Bearbeiten', 'Einreichen']);
  });

  it('sends an action with the version it last read', async () => {
    await load(application({ status: 'SUBMITTED', allowedActions: ['START_REVIEW' as WorkflowAction] }));

    clickButton('Prüfung beginnen');

    const request = http.expectOne(`${BASE}/transitions`);
    expect(request.request.body).toEqual({ action: 'START_REVIEW', comment: null, version: 2 });
    request.flush(application({ status: 'IN_REVIEW', version: 3 }));
    http.expectOne(`${BASE}/history`).flush([]);
  });

  it('asks for a comment before rejecting and does not send a blank one', async () => {
    await load(application({ allowedActions: ['APPROVE', 'REJECT'] }));

    clickButton('Ablehnen');
    await fixture.whenStable();
    clickButton('Ablehnung bestätigen');
    await fixture.whenStable();

    http.expectNone(`${BASE}/transitions`);
    expect((fixture.nativeElement as HTMLElement).querySelector('#reject-comment-error')).not.toBeNull();

    const textarea = (fixture.nativeElement as HTMLElement).querySelector<HTMLTextAreaElement>('#reject-comment')!;
    textarea.value = 'Einkommensnachweise fehlen';
    textarea.dispatchEvent(new Event('input'));
    clickButton('Ablehnung bestätigen');

    const request = http.expectOne(`${BASE}/transitions`);
    expect(request.request.body).toEqual({ action: 'REJECT', comment: 'Einkommensnachweise fehlen', version: 2 });
    request.flush(application({ status: 'REJECTED', version: 3 }));
    http.expectOne(`${BASE}/history`).flush([]);
  });

  it('offers to reload when someone else changed the application and refreshes the list', async () => {
    await load(application({ allowedActions: ['APPROVE', 'REJECT'] }));

    clickButton('Genehmigen');
    http
      .expectOne(`${BASE}/transitions`)
      .flush({ status: 409, code: 'STALE_VERSION' }, { status: 409, statusText: 'Conflict' });
    await fixture.whenStable();

    const alert = (fixture.nativeElement as HTMLElement).querySelector('[role="alert"]')!;
    expect(alert.textContent).toContain('inzwischen von jemand anderem geändert');

    const changed = vi.fn();
    fixture.componentInstance.changed.subscribe(changed);
    clickButton('Neu laden');
    http.expectOne(BASE).flush(application({ status: 'APPROVED', version: 3 }));
    http.expectOne(`${BASE}/history`).flush([]);

    expect(changed).toHaveBeenCalledOnce();
  });
});
