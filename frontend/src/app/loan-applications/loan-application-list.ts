import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, inject, input, output, signal } from '@angular/core';
import { STATUS_LABELS } from '../core/labels';
import { UiError, toUiError } from '../core/error-messages';
import { LoanApplication, LoanApplicationStatus, Page } from '../core/models';
import { LoanApplicationApi } from './loan-application-api';
import { StatusBadge } from './status-badge';

const PAGE_SIZE = 10;

@Component({
  selector: 'app-loan-application-list',
  imports: [CurrencyPipe, StatusBadge],
  templateUrl: './loan-application-list.html',
})
export class LoanApplicationList implements OnInit {
  private readonly api = inject(LoanApplicationApi);

  readonly selectedId = input<string | null>(null);
  readonly selected = output<string>();

  protected readonly statuses = Object.entries(STATUS_LABELS) as [LoanApplicationStatus, string][];
  protected readonly status = signal<LoanApplicationStatus | null>(null);
  protected readonly page = signal(0);
  protected readonly result = signal<Page<LoanApplication> | null>(null);
  protected readonly loading = signal(false);
  protected readonly error = signal<UiError | null>(null);

  ngOnInit(): void {
    this.reload();
  }

  reload(): void {
    this.loading.set(true);
    this.error.set(null);
    this.api.list(this.status(), this.page(), PAGE_SIZE).subscribe({
      next: (page) => {
        this.result.set(page);
        this.loading.set(false);
      },
      error: (error: unknown) => {
        this.error.set(toUiError(error));
        this.loading.set(false);
      },
    });
  }

  protected filterBy(value: string): void {
    this.status.set(value ? (value as LoanApplicationStatus) : null);
    this.page.set(0);
    this.reload();
  }

  protected goToPage(page: number): void {
    this.page.set(page);
    this.reload();
  }
}
