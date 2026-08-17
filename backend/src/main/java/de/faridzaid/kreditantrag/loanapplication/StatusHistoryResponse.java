package de.faridzaid.kreditantrag.loanapplication;

import de.faridzaid.kreditantrag.history.StatusHistoryEntry;
import java.time.Instant;

public record StatusHistoryResponse(
        LoanApplicationStatus fromStatus,
        LoanApplicationStatus toStatus,
        String changedBy,
        Instant changedAt,
        String comment) {

    static StatusHistoryResponse from(StatusHistoryEntry entry) {
        return new StatusHistoryResponse(
                entry.getFromStatus(),
                entry.getToStatus(),
                entry.getChangedBy(),
                entry.getChangedAt(),
                entry.getComment());
    }
}
