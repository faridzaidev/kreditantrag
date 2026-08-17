import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, computed, effect, inject, input, output, signal, untracked } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { ACTION_LABELS, PURPOSE_LABELS, STATUS_LABELS } from '../core/labels';
import { UiError, toUiError } from '../core/error-messages';
import { LoanApplication, StatusHistoryEntry, WorkflowAction } from '../core/models';
import { LoanApplicationApi } from './loan-application-api';
import { StatusBadge } from './status-badge';

@Component({
  selector: 'app-loan-application-detail',
  imports: [CurrencyPipe, DatePipe, ReactiveFormsModule, StatusBadge],
  templateUrl: './loan-application-detail.html',
})
export class LoanApplicationDetail {
  private readonly api = inject(LoanApplicationApi);

  readonly id = input.required<string>();
  /** Emitted after a successful action, so the list can refresh. */
  readonly changed = output<LoanApplication>();
  readonly edit = output<LoanApplication>();

  protected readonly actionLabels = ACTION_LABELS;
  protected readonly purposeLabels = PURPOSE_LABELS;
  protected readonly statusLabels = STATUS_LABELS;

  protected readonly application = signal<LoanApplication | null>(null);
  protected readonly history = signal<StatusHistoryEntry[]>([]);
  protected readonly loading = signal(false);
  protected readonly busy = signal(false);
  protected readonly error = signal<UiError | null>(null);
  protected readonly isStale = computed(() => this.error()?.code === 'STALE_VERSION');
  protected readonly rejecting = signal(false);
  protected readonly rejectForm = new FormGroup({
    comment: new FormControl('', {
      nonNullable: true,
      // Same rule as the backend: required, not only whitespace, at most 500 characters.
      validators: [Validators.required, Validators.pattern(/\S/), Validators.maxLength(500)],
    }),
  });
  protected readonly comment = this.rejectForm.controls.comment;

  constructor() {
    effect(() => {
      const id = this.id();
      untracked(() => this.load(id));
    });
  }

  /** After a stale-version error the list is outdated too, so it is told to refresh. */
  protected reload(): void {
    this.load(this.id(), true);
  }

  protected startAction(action: WorkflowAction): void {
    if (action === 'REJECT') {
      this.rejecting.set(true);
      return;
    }
    this.perform(action, null);
  }

  protected confirmReject(): void {
    if (this.comment.invalid) {
      this.comment.markAsTouched();
      return;
    }
    this.perform('REJECT', this.comment.value.trim());
  }

  protected cancelReject(): void {
    this.rejecting.set(false);
    this.rejectForm.reset();
  }

  private perform(action: WorkflowAction, comment: string | null): void {
    const application = this.application();
    if (!application) {
      return;
    }
    this.busy.set(true);
    this.error.set(null);
    this.api.transition(application.id, action, comment, application.version).subscribe({
      next: (updated) => {
        this.busy.set(false);
        this.cancelReject();
        this.application.set(updated);
        this.api.history(updated.id).subscribe((history) => this.history.set(history));
        this.changed.emit(updated);
      },
      error: (error: unknown) => {
        this.busy.set(false);
        this.error.set(toUiError(error));
      },
    });
  }

  private load(id: string, notifyChanged = false): void {
    this.loading.set(true);
    this.error.set(null);
    this.cancelReject();
    forkJoin([this.api.get(id), this.api.history(id)]).subscribe({
      next: ([application, history]) => {
        this.application.set(application);
        this.history.set(history);
        this.loading.set(false);
        if (notifyChanged) {
          this.changed.emit(application);
        }
      },
      error: (error: unknown) => {
        this.application.set(null);
        this.error.set(toUiError(error));
        this.loading.set(false);
      },
    });
  }
}
