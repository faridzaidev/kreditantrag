package de.faridzaid.kreditantrag.loanapplication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import de.faridzaid.kreditantrag.common.BusinessException;
import de.faridzaid.kreditantrag.common.ErrorCode;
import de.faridzaid.kreditantrag.history.StatusHistoryEntry;
import de.faridzaid.kreditantrag.history.StatusHistoryRepository;
import de.faridzaid.kreditantrag.security.CurrentUser;
import de.faridzaid.kreditantrag.security.Role;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LoanApplicationServiceTest {

    static final CurrentUser CLERK = new CurrentUser("clerk", Set.of(Role.CLERK));
    static final CurrentUser MANAGER = new CurrentUser("manager", Set.of(Role.CLERK, Role.APPROVER));
    static final Instant NOW = Instant.parse("2026-03-01T10:00:00Z");
    static final UUID ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Mock
    LoanApplicationRepository applications;

    @Mock
    StatusHistoryRepository history;

    LoanApplicationService service;

    @BeforeEach
    void setUp() {
        service = new LoanApplicationService(applications, history, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void createSavesDraftWithNumberFromSequenceAndWritesHistory() {
        when(applications.nextApplicationNumber()).thenReturn(42L);

        var response = service.create(new CreateLoanApplicationRequest(
                "Max Mustermann", new BigDecimal("15000.00"), 36, LoanPurpose.VEHICLE), CLERK);

        assertThat(response.applicationNumber()).isEqualTo("KA-2026-000042");
        assertThat(response.status()).isEqualTo(LoanApplicationStatus.DRAFT);
        verify(applications).save(any(LoanApplication.class));
        var entry = capturedHistoryEntry();
        assertThat(entry.getFromStatus()).isNull();
        assertThat(entry.getToStatus()).isEqualTo(LoanApplicationStatus.DRAFT);
        assertThat(entry.getChangedBy()).isEqualTo("clerk");
        assertThat(entry.getChangedAt()).isEqualTo(NOW);
    }

    @Test
    void transitionWritesOneHistoryEntryWithComment() {
        when(applications.findById(ID)).thenReturn(Optional.of(draftBy(CLERK)));

        service.transition(ID, new TransitionRequest(WorkflowAction.SUBMIT, "  Unterlagen vollständig ", 0L), CLERK);

        var entry = capturedHistoryEntry();
        assertThat(entry.getFromStatus()).isEqualTo(LoanApplicationStatus.DRAFT);
        assertThat(entry.getToStatus()).isEqualTo(LoanApplicationStatus.SUBMITTED);
        assertThat(entry.getComment()).isEqualTo("Unterlagen vollständig");
    }

    @Test
    void nothingIsSavedWhenFourEyesRuleIsViolated() {
        var application = draftBy(MANAGER);
        application.perform(WorkflowAction.SUBMIT, null, 0, MANAGER, NOW);
        when(applications.findById(ID)).thenReturn(Optional.of(application));

        assertThatThrownBy(() -> service.transition(ID, new TransitionRequest(WorkflowAction.START_REVIEW, null, 0L), MANAGER))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.code()).isEqualTo(ErrorCode.FOUR_EYES_VIOLATION));

        verifyNoInteractions(history);
        verify(applications, never()).flush();
        assertThat(application.getStatus()).isEqualTo(LoanApplicationStatus.SUBMITTED);
    }

    @Test
    void missingRejectCommentIsReportedBeforeLookingUpTheApplication() {
        assertThatThrownBy(() -> service.transition(ID, new TransitionRequest(WorkflowAction.REJECT, " ", 0L), MANAGER))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.code()).isEqualTo(ErrorCode.COMMENT_REQUIRED));

        verifyNoInteractions(applications, history);
    }

    @Test
    void unknownApplicationIsNotFound() {
        when(applications.findById(ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(ID, CLERK))
                .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.NOT_FOUND));
    }

    @Test
    void updateDoesNotWriteHistory() {
        when(applications.findById(ID)).thenReturn(Optional.of(draftBy(CLERK)));

        var response = service.update(ID, new UpdateLoanApplicationRequest(
                "Max Mustermann", new BigDecimal("18000.00"), 48, LoanPurpose.VEHICLE, 0L), CLERK);

        assertThat(response.amount()).isEqualByComparingTo("18000.00");
        verify(applications).flush();
        verifyNoInteractions(history);
    }

    private StatusHistoryEntry capturedHistoryEntry() {
        var captor = ArgumentCaptor.forClass(StatusHistoryEntry.class);
        verify(history).save(captor.capture());
        return captor.getValue();
    }

    private static LoanApplication draftBy(CurrentUser creator) {
        return LoanApplication.createDraft("KA-2026-000001", "Max Mustermann", new BigDecimal("15000.00"), 36,
                LoanPurpose.VEHICLE, creator, NOW);
    }
}
