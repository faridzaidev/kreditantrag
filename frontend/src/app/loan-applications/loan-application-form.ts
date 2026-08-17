import { Component, OnInit, inject, input, output, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { PURPOSE_LABELS } from '../core/labels';
import { UiError, toUiError } from '../core/error-messages';
import { LoanApplication, LoanApplicationInput, LoanPurpose } from '../core/models';
import { LoanApplicationApi } from './loan-application-api';

/** Creates a draft, or edits one when {@link application} is set. Limits match the backend. */
@Component({
  selector: 'app-loan-application-form',
  imports: [ReactiveFormsModule],
  templateUrl: './loan-application-form.html',
})
export class LoanApplicationForm implements OnInit {
  private readonly api = inject(LoanApplicationApi);

  readonly application = input<LoanApplication | null>(null);
  readonly saved = output<LoanApplication>();
  readonly cancelled = output<void>();

  protected readonly purposes = Object.entries(PURPOSE_LABELS) as [LoanPurpose, string][];
  protected readonly form = new FormGroup({
    applicantName: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.pattern(/\S/), Validators.minLength(2), Validators.maxLength(120)],
    }),
    amount: new FormControl<number | null>(null, [
      Validators.required,
      Validators.min(1000),
      Validators.max(1000000),
      Validators.pattern(/^\d+(\.\d{1,2})?$/),
    ]),
    termMonths: new FormControl<number | null>(null, [
      Validators.required,
      Validators.min(6),
      Validators.max(360),
      Validators.pattern(/^\d+$/),
    ]),
    purpose: new FormControl<LoanPurpose | null>(null, Validators.required),
  });
  protected readonly saving = signal(false);
  protected readonly error = signal<UiError | null>(null);

  ngOnInit(): void {
    const application = this.application();
    if (application) {
      this.form.setValue({
        applicantName: application.applicantName,
        amount: application.amount,
        termMonths: application.termMonths,
        purpose: application.purpose,
      });
    }
  }

  protected showError(name: keyof typeof this.form.controls): boolean {
    const control = this.form.controls[name];
    return control.invalid && control.touched;
  }

  protected submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    // Safe after the validity check: every control is required.
    const input = this.form.getRawValue() as LoanApplicationInput;
    const application = this.application();
    const request = application
      ? this.api.update(application.id, input, application.version)
      : this.api.create(input);
    this.saving.set(true);
    this.error.set(null);
    request.subscribe({
      next: (result) => {
        this.saving.set(false);
        this.saved.emit(result);
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.error.set(toUiError(error));
      },
    });
  }
}
