import { LoanApplicationStatus, LoanPurpose, WorkflowAction } from './models';

export const STATUS_LABELS: Record<LoanApplicationStatus, string> = {
  DRAFT: 'Entwurf',
  SUBMITTED: 'Eingereicht',
  IN_REVIEW: 'In Prüfung',
  APPROVED: 'Genehmigt',
  REJECTED: 'Abgelehnt',
};

export const ACTION_LABELS: Record<WorkflowAction, string> = {
  SUBMIT: 'Einreichen',
  START_REVIEW: 'Prüfung beginnen',
  APPROVE: 'Genehmigen',
  REJECT: 'Ablehnen',
};

export const PURPOSE_LABELS: Record<LoanPurpose, string> = {
  REAL_ESTATE: 'Immobilie',
  VEHICLE: 'Fahrzeug',
  WORKING_CAPITAL: 'Betriebsmittel',
  OTHER: 'Sonstiges',
};
