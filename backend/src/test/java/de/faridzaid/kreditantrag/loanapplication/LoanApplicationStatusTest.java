package de.faridzaid.kreditantrag.loanapplication;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class LoanApplicationStatusTest {

    /** Every combination of status and action; an empty target means the action is refused. */
    @ParameterizedTest(name = "{0} + {1} -> {2}")
    @CsvSource({
            "DRAFT,     SUBMIT,       SUBMITTED",
            "DRAFT,     START_REVIEW, ",
            "DRAFT,     APPROVE,      ",
            "DRAFT,     REJECT,       ",
            "SUBMITTED, SUBMIT,       ",
            "SUBMITTED, START_REVIEW, IN_REVIEW",
            "SUBMITTED, APPROVE,      ",
            "SUBMITTED, REJECT,       ",
            "IN_REVIEW, SUBMIT,       ",
            "IN_REVIEW, START_REVIEW, ",
            "IN_REVIEW, APPROVE,      APPROVED",
            "IN_REVIEW, REJECT,       REJECTED",
            "APPROVED,  SUBMIT,       ",
            "APPROVED,  START_REVIEW, ",
            "APPROVED,  APPROVE,      ",
            "APPROVED,  REJECT,       ",
            "REJECTED,  SUBMIT,       ",
            "REJECTED,  START_REVIEW, ",
            "REJECTED,  APPROVE,      ",
            "REJECTED,  REJECT,       ",
    })
    void transitionTable(LoanApplicationStatus from, WorkflowAction action, LoanApplicationStatus expected) {
        assertThat(from.next(action)).isEqualTo(Optional.ofNullable(expected));
    }
}
