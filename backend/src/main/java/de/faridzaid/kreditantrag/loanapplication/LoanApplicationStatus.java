package de.faridzaid.kreditantrag.loanapplication;

import java.util.Optional;

public enum LoanApplicationStatus {
    DRAFT,
    SUBMITTED,
    IN_REVIEW,
    APPROVED,
    REJECTED;

    /**
     * The single definition of the workflow. An empty result means the action is not allowed
     * in this status; APPROVED and REJECTED have no outgoing transitions, so they are final.
     */
    public Optional<LoanApplicationStatus> next(WorkflowAction action) {
        LoanApplicationStatus target = switch (action) {
            case SUBMIT -> this == DRAFT ? SUBMITTED : null;
            case START_REVIEW -> this == SUBMITTED ? IN_REVIEW : null;
            case APPROVE -> this == IN_REVIEW ? APPROVED : null;
            case REJECT -> this == IN_REVIEW ? REJECTED : null;
        };
        return Optional.ofNullable(target);
    }
}
