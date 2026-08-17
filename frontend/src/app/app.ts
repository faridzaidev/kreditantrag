import { Component, inject, signal, viewChild } from '@angular/core';
import { AuthService } from './core/auth.service';
import { LoanApplication } from './core/models';
import { LoanApplicationDetail } from './loan-applications/loan-application-detail';
import { LoanApplicationForm } from './loan-applications/loan-application-form';
import { LoanApplicationList } from './loan-applications/loan-application-list';
import { Login } from './login/login';

type Panel =
  | { kind: 'empty' }
  | { kind: 'detail'; id: string }
  | { kind: 'create' }
  | { kind: 'edit'; application: LoanApplication };

@Component({
  selector: 'app-root',
  imports: [Login, LoanApplicationList, LoanApplicationDetail, LoanApplicationForm],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  protected readonly auth = inject(AuthService);
  protected readonly panel = signal<Panel>({ kind: 'empty' });
  private readonly list = viewChild(LoanApplicationList);

  protected selectedId(): string | null {
    const panel = this.panel();
    return panel.kind === 'detail' ? panel.id : panel.kind === 'edit' ? panel.application.id : null;
  }

  protected show(id: string): void {
    this.panel.set({ kind: 'detail', id });
  }

  protected saved(application: LoanApplication): void {
    this.panel.set({ kind: 'detail', id: application.id });
    this.refreshList();
  }

  protected refreshList(): void {
    this.list()?.reload();
  }

  protected cancelForm(): void {
    const id = this.selectedId();
    this.panel.set(id ? { kind: 'detail', id } : { kind: 'empty' });
  }

  protected logout(): void {
    this.panel.set({ kind: 'empty' });
    this.auth.logout();
  }
}
