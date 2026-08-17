package de.faridzaid.kreditantrag.loanapplication;

import java.math.BigDecimal;
import de.faridzaid.kreditantrag.security.CurrentUser;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record LoanApplicationResponse(
        UUID id,
        String applicationNumber,
        String applicantName,
        BigDecimal amount,
        int termMonths,
        LoanPurpose purpose,
        LoanApplicationStatus status,
        String createdBy,
        Instant createdAt,
        Instant updatedAt,
        long version,
        Set<WorkflowAction> allowedActions,
        boolean editable) {

    /** {@code allowedActions} and {@code editable} depend on who asks. */
    static LoanApplicationResponse from(LoanApplication application, CurrentUser user) {
        return new LoanApplicationResponse(
                application.getId(),
                application.getApplicationNumber(),
                application.getApplicantName(),
                application.getAmount(),
                application.getTermMonths(),
                application.getPurpose(),
                application.getStatus(),
                application.getCreatedBy(),
                application.getCreatedAt(),
                application.getUpdatedAt(),
                application.getVersion(),
                application.allowedActions(user),
                application.isEditableBy(user));
    }
}
