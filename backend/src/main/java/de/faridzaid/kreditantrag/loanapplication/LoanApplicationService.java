package de.faridzaid.kreditantrag.loanapplication;

import de.faridzaid.kreditantrag.common.BusinessException;
import de.faridzaid.kreditantrag.common.ErrorCode;
import de.faridzaid.kreditantrag.history.StatusHistoryEntry;
import de.faridzaid.kreditantrag.history.StatusHistoryRepository;
import de.faridzaid.kreditantrag.security.CurrentUser;
import java.time.Clock;
import java.time.Instant;
import java.time.Year;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class LoanApplicationService {

    // Application numbers grow with creation time, so they break ties between equal timestamps.
    private static final Sort NEWEST_FIRST = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("applicationNumber"));

    private final LoanApplicationRepository applications;
    private final StatusHistoryRepository history;
    private final Clock clock;

    public LoanApplicationService(LoanApplicationRepository applications, StatusHistoryRepository history, Clock clock) {
        this.applications = applications;
        this.history = history;
        this.clock = clock;
    }

    public LoanApplicationResponse create(CreateLoanApplicationRequest request, CurrentUser user) {
        Instant now = clock.instant();
        var application = LoanApplication.createDraft(nextApplicationNumber(), request.applicantName(),
                request.amount(), request.termMonths(), request.purpose(), user, now);
        applications.save(application);
        history.save(new StatusHistoryEntry(application.getId(), null, application.getStatus(), user.username(), now, null));
        return LoanApplicationResponse.from(application, user);
    }

    @Transactional(readOnly = true)
    public PageResponse<LoanApplicationResponse> list(LoanApplicationStatus status, int page, int size, CurrentUser user) {
        var pageable = PageRequest.of(page, size, NEWEST_FIRST);
        var result = status == null ? applications.findAll(pageable) : applications.findByStatus(status, pageable);
        return PageResponse.from(result, application -> LoanApplicationResponse.from(application, user));
    }

    @Transactional(readOnly = true)
    public LoanApplicationResponse get(UUID id, CurrentUser user) {
        return LoanApplicationResponse.from(load(id), user);
    }

    public LoanApplicationResponse update(UUID id, UpdateLoanApplicationRequest request, CurrentUser user) {
        var application = load(id);
        application.updateDraft(request.applicantName(), request.amount(), request.termMonths(), request.purpose(),
                request.version(), user, clock.instant());
        return flushed(application, user);
    }

    public LoanApplicationResponse transition(UUID id, TransitionRequest request, CurrentUser user) {
        // Checked before loading because a missing comment (400) must win over an unknown id (404).
        LoanApplication.requireCommentIfNeeded(request.action(), request.comment());
        var application = load(id);
        var from = application.getStatus();
        Instant now = clock.instant();
        application.perform(request.action(), request.comment(), request.version(), user, now);
        history.save(new StatusHistoryEntry(application.getId(), from, application.getStatus(), user.username(), now,
                blankToNull(request.comment())));
        return flushed(application, user);
    }

    @Transactional(readOnly = true)
    public List<StatusHistoryResponse> history(UUID id) {
        if (!applications.existsById(id)) {
            throw notFound();
        }
        return history.findByLoanApplicationIdOrderByChangedAtAsc(id).stream()
                .map(StatusHistoryResponse::from)
                .toList();
    }

    /**
     * Hibernate increments the version only when it flushes. Flushing here lets the response carry
     * the new version and surfaces a concurrent update as an exception inside this method.
     */
    private LoanApplicationResponse flushed(LoanApplication application, CurrentUser user) {
        applications.flush();
        return LoanApplicationResponse.from(application, user);
    }

    private LoanApplication load(UUID id) {
        return applications.findById(id).orElseThrow(LoanApplicationService::notFound);
    }

    private String nextApplicationNumber() {
        return "KA-%d-%06d".formatted(Year.now(clock).getValue(), applications.nextApplicationNumber());
    }

    private static BusinessException notFound() {
        return new BusinessException(ErrorCode.NOT_FOUND, "Loan application not found.");
    }

    private static String blankToNull(String comment) {
        return comment == null || comment.isBlank() ? null : comment.strip();
    }
}
