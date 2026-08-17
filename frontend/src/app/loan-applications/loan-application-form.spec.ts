import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { LoanApplicationForm } from './loan-application-form';

describe('LoanApplicationForm', () => {
  let fixture: ComponentFixture<LoanApplicationForm>;
  let http: HttpTestingController;

  beforeEach(async () => {
    TestBed.configureTestingModule({
      imports: [LoanApplicationForm],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    fixture = TestBed.createComponent(LoanApplicationForm);
    http = TestBed.inject(HttpTestingController);
    await fixture.whenStable();
  });

  afterEach(() => http.verify());

  function element(): HTMLElement {
    return fixture.nativeElement as HTMLElement;
  }

  function type(id: string, value: string): void {
    const input = element().querySelector<HTMLInputElement>(`#${id}`)!;
    input.value = value;
    input.dispatchEvent(new Event('input'));
  }

  function choosePurpose(label: string): void {
    const select = element().querySelector<HTMLSelectElement>('#purpose')!;
    select.selectedIndex = Array.from(select.options).findIndex((option) => option.text === label);
    select.dispatchEvent(new Event('change'));
  }

  async function submit(): Promise<void> {
    element().querySelector('form')!.dispatchEvent(new Event('submit'));
    await fixture.whenStable();
  }

  function errorIds(): string[] {
    return Array.from(element().querySelectorAll('.field-error'), (error) => error.id);
  }

  it('shows an error for every missing field and sends nothing', async () => {
    await submit();

    expect(errorIds()).toEqual(['applicantName-error', 'amount-error', 'termMonths-error', 'purpose-error']);
    http.expectNone('/api/v1/loan-applications');
  });

  it('applies the same limits as the backend', async () => {
    type('applicantName', 'A');
    type('amount', '999.99');
    type('termMonths', '361');
    choosePurpose('Fahrzeug');
    await submit();

    expect(errorIds()).toEqual(['applicantName-error', 'amount-error', 'termMonths-error']);
  });

  it('rejects amounts with more than two decimal places', async () => {
    type('applicantName', 'Max Mustermann');
    type('amount', '5000.123');
    type('termMonths', '12');
    choosePurpose('Sonstiges');
    await submit();

    expect(errorIds()).toEqual(['amount-error']);
  });

  it('creates a draft from valid input', async () => {
    type('applicantName', 'Erika Beispiel');
    type('amount', '15000.50');
    type('termMonths', '36');
    choosePurpose('Fahrzeug');
    await submit();

    const request = http.expectOne('/api/v1/loan-applications');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({
      applicantName: 'Erika Beispiel',
      amount: 15000.5,
      termMonths: 36,
      purpose: 'VEHICLE',
    });
  });
});
