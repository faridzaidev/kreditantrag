import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  LoanApplication,
  LoanApplicationInput,
  LoanApplicationStatus,
  Page,
  StatusHistoryEntry,
  WorkflowAction,
} from '../core/models';

const BASE = '/api/v1/loan-applications';

@Injectable({ providedIn: 'root' })
export class LoanApplicationApi {
  private readonly http = inject(HttpClient);

  list(status: LoanApplicationStatus | null, page: number, size: number): Observable<Page<LoanApplication>> {
    let params = new HttpParams().set('page', page).set('size', size);
    if (status) {
      params = params.set('status', status);
    }
    return this.http.get<Page<LoanApplication>>(BASE, { params });
  }

  get(id: string): Observable<LoanApplication> {
    return this.http.get<LoanApplication>(`${BASE}/${id}`);
  }

  history(id: string): Observable<StatusHistoryEntry[]> {
    return this.http.get<StatusHistoryEntry[]>(`${BASE}/${id}/history`);
  }

  create(input: LoanApplicationInput): Observable<LoanApplication> {
    return this.http.post<LoanApplication>(BASE, input);
  }

  update(id: string, input: LoanApplicationInput, version: number): Observable<LoanApplication> {
    return this.http.put<LoanApplication>(`${BASE}/${id}`, { ...input, version });
  }

  transition(id: string, action: WorkflowAction, comment: string | null, version: number): Observable<LoanApplication> {
    return this.http.post<LoanApplication>(`${BASE}/${id}/transitions`, { action, comment, version });
  }
}
