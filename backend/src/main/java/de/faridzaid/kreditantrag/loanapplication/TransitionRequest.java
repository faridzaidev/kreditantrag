package de.faridzaid.kreditantrag.loanapplication;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TransitionRequest(
        @NotNull WorkflowAction action,
        @Size(max = 500) String comment,
        @NotNull Long version) {
}
