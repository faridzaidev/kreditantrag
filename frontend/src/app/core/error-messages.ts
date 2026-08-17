import { HttpErrorResponse } from '@angular/common/http';
import { ProblemDetails } from './models';

const MESSAGES: Record<string, string> = {
  VALIDATION_FAILED: 'Die Eingaben sind ungültig. Bitte prüfen Sie die markierten Felder.',
  COMMENT_REQUIRED: 'Für eine Ablehnung ist eine Begründung erforderlich.',
  UNAUTHENTICATED: 'Sie sind nicht (mehr) angemeldet. Bitte melden Sie sich erneut an.',
  ACCESS_DENIED: 'Für diese Aktion fehlt Ihnen die Berechtigung.',
  NOT_CREATOR: 'Nur die Person, die den Antrag erstellt hat, darf diese Aktion ausführen.',
  FOUR_EYES_VIOLATION:
    'Vier-Augen-Prinzip: Sie dürfen einen selbst erstellten Antrag nicht prüfen oder entscheiden.',
  NOT_FOUND: 'Der Antrag wurde nicht gefunden.',
  INVALID_TRANSITION: 'Diese Aktion ist im aktuellen Status des Antrags nicht möglich.',
  NOT_EDITABLE: 'Nur Entwürfe können bearbeitet werden.',
  STALE_VERSION: 'Der Antrag wurde inzwischen von jemand anderem geändert.',
};

export interface UiError {
  code?: string;
  message: string;
}

/** Turns any HTTP error into a German message; the backend's English detail is never shown. */
export function toUiError(error: unknown): UiError {
  if (error instanceof HttpErrorResponse) {
    if (error.status === 0) {
      return { message: 'Der Server ist nicht erreichbar. Bitte versuchen Sie es später erneut.' };
    }
    const code = (error.error as ProblemDetails | null)?.code;
    if (code && MESSAGES[code]) {
      return { code, message: MESSAGES[code] };
    }
  }
  return { message: 'Ein unerwarteter Fehler ist aufgetreten.' };
}
