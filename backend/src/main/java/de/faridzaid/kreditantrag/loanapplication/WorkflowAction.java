package de.faridzaid.kreditantrag.loanapplication;

import de.faridzaid.kreditantrag.security.Role;

/**
 * Who may run an action. Which status an action leads to is defined in
 * {@link LoanApplicationStatus#next(WorkflowAction)}.
 */
public enum WorkflowAction {
    SUBMIT(Role.CLERK, true),
    START_REVIEW(Role.APPROVER, false),
    APPROVE(Role.APPROVER, false),
    REJECT(Role.APPROVER, false);

    private final Role requiredRole;
    private final boolean creatorOnly;

    WorkflowAction(Role requiredRole, boolean creatorOnly) {
        this.requiredRole = requiredRole;
        this.creatorOnly = creatorOnly;
    }

    public Role requiredRole() {
        return requiredRole;
    }

    /** {@code true}: only the creator may run it. {@code false}: the creator must not (four-eyes principle). */
    public boolean creatorOnly() {
        return creatorOnly;
    }

    public boolean requiresComment() {
        return this == REJECT;
    }
}
