package de.faridzaid.kreditantrag.loanapplication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import de.faridzaid.kreditantrag.common.BusinessException;
import de.faridzaid.kreditantrag.common.ErrorCode;
import de.faridzaid.kreditantrag.security.CurrentUser;
import de.faridzaid.kreditantrag.security.Role;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class LoanApplicationTest {

    static final CurrentUser CLERK = new CurrentUser("clerk", Set.of(Role.CLERK));
    static final CurrentUser OTHER_CLERK = new CurrentUser("clerk2", Set.of(Role.CLERK));
    static final CurrentUser APPROVER = new CurrentUser("approver", Set.of(Role.APPROVER));
    static final CurrentUser MANAGER = new CurrentUser("manager", Set.of(Role.CLERK, Role.APPROVER));
    static final Instant NOW = Instant.parse("2026-03-01T10:00:00Z");

    // Outside Hibernate the version never increments, so a fresh entity always has version 0.
    static final long VERSION = 0;

    @Test
    void newApplicationIsADraftOwnedByItsCreator() {
        var application = draftBy(CLERK);

        assertThat(application.getStatus()).isEqualTo(LoanApplicationStatus.DRAFT);
        assertThat(application.getCreatedBy()).isEqualTo("clerk");
        assertThat(application.getCreatedAt()).isEqualTo(NOW);
    }

    @Test
    void creatorCanSubmitOwnDraft() {
        var application = draftBy(CLERK);

        application.perform(WorkflowAction.SUBMIT, null, VERSION, CLERK, NOW);

        assertThat(application.getStatus()).isEqualTo(LoanApplicationStatus.SUBMITTED);
    }

    @Test
    void clerkCannotSubmitSomeoneElsesDraft() {
        var application = draftBy(CLERK);

        assertRefused(ErrorCode.NOT_CREATOR,
                () -> application.perform(WorkflowAction.SUBMIT, null, VERSION, OTHER_CLERK, NOW));
    }

    @Test
    void clerkCannotStartReview() {
        var application = submittedBy(CLERK);

        assertRefused(ErrorCode.ACCESS_DENIED,
                () -> application.perform(WorkflowAction.START_REVIEW, null, VERSION, OTHER_CLERK, NOW));
    }

    @Test
    void approverCanApproveSomeoneElsesApplication() {
        var application = inReviewCreatedBy(CLERK);

        application.perform(WorkflowAction.APPROVE, null, VERSION, APPROVER, NOW);

        assertThat(application.getStatus()).isEqualTo(LoanApplicationStatus.APPROVED);
    }

    @Test
    void approverCannotReviewOwnApplication() {
        var application = submittedBy(MANAGER);

        assertRefused(ErrorCode.FOUR_EYES_VIOLATION,
                () -> application.perform(WorkflowAction.START_REVIEW, null, VERSION, MANAGER, NOW));
    }

    @Test
    void approverCannotApproveOwnApplication() {
        var application = inReviewCreatedBy(MANAGER);

        assertRefused(ErrorCode.FOUR_EYES_VIOLATION,
                () -> application.perform(WorkflowAction.APPROVE, null, VERSION, MANAGER, NOW));
    }

    @Test
    void approverCannotRejectOwnApplication() {
        var application = inReviewCreatedBy(MANAGER);

        assertRefused(ErrorCode.FOUR_EYES_VIOLATION,
                () -> application.perform(WorkflowAction.REJECT, "Not convincing", VERSION, MANAGER, NOW));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t\n"})
    void rejectRequiresComment(String comment) {
        var application = inReviewCreatedBy(CLERK);

        assertRefused(ErrorCode.COMMENT_REQUIRED,
                () -> application.perform(WorkflowAction.REJECT, comment, VERSION, APPROVER, NOW));
        assertThat(application.getStatus()).isEqualTo(LoanApplicationStatus.IN_REVIEW);
    }

    @Test
    void rejectWithCommentEndsInRejected() {
        var application = inReviewCreatedBy(CLERK);

        application.perform(WorkflowAction.REJECT, "Income documents missing", VERSION, APPROVER, NOW);

        assertThat(application.getStatus()).isEqualTo(LoanApplicationStatus.REJECTED);
    }

    @Test
    void missingCommentIsReportedBeforeMissingRole() {
        var application = inReviewCreatedBy(MANAGER);

        assertRefused(ErrorCode.COMMENT_REQUIRED,
                () -> application.perform(WorkflowAction.REJECT, "", VERSION, CLERK, NOW));
    }

    @Test
    void fourEyesViolationIsReportedBeforeInvalidTransition() {
        var application = draftBy(MANAGER);

        assertRefused(ErrorCode.FOUR_EYES_VIOLATION,
                () -> application.perform(WorkflowAction.APPROVE, null, VERSION, MANAGER, NOW));
    }

    @Test
    void approvedApplicationIsFinal() {
        var application = inReviewCreatedBy(CLERK);
        application.perform(WorkflowAction.APPROVE, null, VERSION, APPROVER, NOW);

        assertRefused(ErrorCode.INVALID_TRANSITION,
                () -> application.perform(WorkflowAction.REJECT, "Changed my mind", VERSION, APPROVER, NOW));
    }

    @Test
    void staleVersionIsRefused() {
        var application = submittedBy(CLERK);

        assertRefused(ErrorCode.STALE_VERSION,
                () -> application.perform(WorkflowAction.START_REVIEW, null, VERSION + 1, APPROVER, NOW));
        assertThat(application.getStatus()).isEqualTo(LoanApplicationStatus.SUBMITTED);
    }

    @Test
    void creatorCanEditOwnDraft() {
        var application = draftBy(CLERK);
        var later = NOW.plusSeconds(60);

        application.updateDraft("Erika Beispiel", new BigDecimal("20000.00"), 48, LoanPurpose.OTHER, VERSION, CLERK, later);

        assertThat(application.getApplicantName()).isEqualTo("Erika Beispiel");
        assertThat(application.getAmount()).isEqualByComparingTo("20000.00");
        assertThat(application.getTermMonths()).isEqualTo(48);
        assertThat(application.getPurpose()).isEqualTo(LoanPurpose.OTHER);
        assertThat(application.getUpdatedAt()).isEqualTo(later);
    }

    @Test
    void onlyCreatorCanEditDraft() {
        var application = draftBy(CLERK);

        assertRefused(ErrorCode.NOT_CREATOR, () -> application.updateDraft(
                "Erika Beispiel", new BigDecimal("20000.00"), 48, LoanPurpose.OTHER, VERSION, OTHER_CLERK, NOW));
    }

    @Test
    void submittedApplicationCannotBeEdited() {
        var application = submittedBy(CLERK);

        assertRefused(ErrorCode.NOT_EDITABLE, () -> application.updateDraft(
                "Erika Beispiel", new BigDecimal("20000.00"), 48, LoanPurpose.OTHER, VERSION, CLERK, NOW));
        assertThat(application.getApplicantName()).isEqualTo("Max Mustermann");
    }

    @Test
    void allowedActionsFollowRolesAndFourEyesPrinciple() {
        var application = submittedBy(MANAGER);

        assertThat(application.allowedActions(MANAGER)).isEmpty();
        assertThat(application.allowedActions(CLERK)).isEmpty();
        assertThat(application.allowedActions(APPROVER)).containsExactly(WorkflowAction.START_REVIEW);
    }

    @Test
    void allowedActionsInReviewAreApproveAndReject() {
        var application = inReviewCreatedBy(CLERK);

        assertThat(application.allowedActions(APPROVER)).containsExactly(WorkflowAction.APPROVE, WorkflowAction.REJECT);
        assertThat(application.allowedActions(MANAGER)).containsExactly(WorkflowAction.APPROVE, WorkflowAction.REJECT);
    }

    @Test
    void onlyCreatorMaySubmitAndEditDraft() {
        var application = draftBy(MANAGER);

        assertThat(application.allowedActions(MANAGER)).containsExactly(WorkflowAction.SUBMIT);
        assertThat(application.isEditableBy(MANAGER)).isTrue();
        assertThat(application.allowedActions(CLERK)).isEmpty();
        assertThat(application.isEditableBy(CLERK)).isFalse();
    }

    private static LoanApplication draftBy(CurrentUser creator) {
        return LoanApplication.createDraft("KA-2026-000001", "Max Mustermann", new BigDecimal("15000.00"), 36,
                LoanPurpose.VEHICLE, creator, NOW);
    }

    private static LoanApplication submittedBy(CurrentUser creator) {
        var application = draftBy(creator);
        application.perform(WorkflowAction.SUBMIT, null, VERSION, creator, NOW);
        return application;
    }

    private static LoanApplication inReviewCreatedBy(CurrentUser creator) {
        var application = submittedBy(creator);
        application.perform(WorkflowAction.START_REVIEW, null, VERSION, APPROVER, NOW);
        return application;
    }

    private static void assertRefused(ErrorCode expected, ThrowingCallable call) {
        assertThatThrownBy(call)
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.code()).isEqualTo(expected));
    }
}
