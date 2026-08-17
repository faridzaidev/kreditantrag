export type Role = 'CLERK' | 'APPROVER';
export type LoanApplicationStatus = 'DRAFT' | 'SUBMITTED' | 'IN_REVIEW' | 'APPROVED' | 'REJECTED';
export type WorkflowAction = 'SUBMIT' | 'START_REVIEW' | 'APPROVE' | 'REJECT';
export type LoanPurpose = 'REAL_ESTATE' | 'VEHICLE' | 'WORKING_CAPITAL' | 'OTHER';

export interface CurrentUser {
  username: string;
  roles: Role[];
}

export interface LoanApplication {
  id: string;
  applicationNumber: string;
  applicantName: string;
  amount: number;
  termMonths: number;
  purpose: LoanPurpose;
  status: LoanApplicationStatus;
  createdBy: string;
  createdAt: string;
  updatedAt: string;
  version: number;
  allowedActions: WorkflowAction[];
  editable: boolean;
}

export interface LoanApplicationInput {
  applicantName: string;
  amount: number;
  termMonths: number;
  purpose: LoanPurpose;
}

export interface StatusHistoryEntry {
  fromStatus: LoanApplicationStatus | null;
  toStatus: LoanApplicationStatus;
  changedBy: string;
  changedAt: string;
  comment: string | null;
}

export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

/** RFC 9457 problem details as returned by the backend. */
export interface ProblemDetails {
  status: number;
  detail?: string;
  code?: string;
  errors?: { field: string; message: string }[];
}
