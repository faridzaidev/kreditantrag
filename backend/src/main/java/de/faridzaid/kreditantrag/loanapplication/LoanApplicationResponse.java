package de.faridzaid.kreditantrag.loanapplication;

import java.math.BigDecimal;
import java.time.Instant;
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
        long version) {

    static LoanApplicationResponse from(LoanApplication application) {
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
                application.getVersion());
    }
}
