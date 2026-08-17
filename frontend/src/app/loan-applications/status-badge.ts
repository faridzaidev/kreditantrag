import { Component, computed, input } from '@angular/core';
import { STATUS_LABELS } from '../core/labels';
import { LoanApplicationStatus } from '../core/models';

/** Colour is only a supplement: every badge shows the status as text. */
@Component({
  selector: 'app-status-badge',
  template: `<span class="badge" [class]="'badge badge-' + status().toLowerCase()">{{ label() }}</span>`,
})
export class StatusBadge {
  readonly status = input.required<LoanApplicationStatus>();
  protected readonly label = computed(() => STATUS_LABELS[this.status()]);
}
