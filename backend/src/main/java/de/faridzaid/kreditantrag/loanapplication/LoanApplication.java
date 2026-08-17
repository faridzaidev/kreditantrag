package de.faridzaid.kreditantrag.loanapplication;

import de.faridzaid.kreditantrag.common.BusinessException;
import de.faridzaid.kreditantrag.common.ErrorCode;
import de.faridzaid.kreditantrag.security.CurrentUser;
import de.faridzaid.kreditantrag.security.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * A loan application and its business rules. Field limits are checked by Bean Validation at the
 * API and by check constraints in the database; this class guards the workflow.
 */
@Entity
@Table(name = "loan_application")
public class LoanApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(updatable = false)
    private String applicationNumber;

    private String applicantName;

    @Column(precision = 12, scale = 2)
    private BigDecimal amount;

    private int termMonths;

    @Enumerated(EnumType.STRING)
    private LoanPurpose purpose;

    @Enumerated(EnumType.STRING)
    private LoanApplicationStatus status;

    @Column(updatable = false)
    private String createdBy;

    @Column(updatable = false)
    private Instant createdAt;

    private Instant updatedAt;

    @Version
    private long version;

    protected LoanApplication() {
        // for JPA
    }

    public static LoanApplication createDraft(String applicationNumber, String applicantName, BigDecimal amount,
                                              int termMonths, LoanPurpose purpose, CurrentUser creator, Instant now) {
        var application = new LoanApplication();
        application.applicationNumber = applicationNumber;
        application.applicantName = applicantName;
        application.amount = amount;
        application.termMonths = termMonths;
        application.purpose = purpose;
        application.status = LoanApplicationStatus.DRAFT;
        application.createdBy = creator.username();
        application.createdAt = now;
        application.updatedAt = now;
        return application;
    }

    public void updateDraft(String applicantName, BigDecimal amount, int termMonths, LoanPurpose purpose,
                            long expectedVersion, CurrentUser user, Instant now) {
        if (!isCreator(user)) {
            throw new BusinessException(ErrorCode.NOT_CREATOR, "Only the creator can edit this application.");
        }
        checkVersion(expectedVersion);
        if (status != LoanApplicationStatus.DRAFT) {
            throw new BusinessException(ErrorCode.NOT_EDITABLE, "Only drafts can be edited.");
        }
        this.applicantName = applicantName;
        this.amount = amount;
        this.termMonths = termMonths;
        this.purpose = purpose;
        this.updatedAt = now;
    }

    /**
     * Runs a workflow action. The checks follow the order the API promises:
     * 400 (comment), 403 (role, creator rules), 409 (version, transition).
     */
    public void perform(WorkflowAction action, String comment, long expectedVersion, CurrentUser user, Instant now) {
        requireCommentIfNeeded(action, comment);
        checkPermission(action, user);
        checkVersion(expectedVersion);
        this.status = status.next(action).orElseThrow(() -> new BusinessException(ErrorCode.INVALID_TRANSITION,
                "Action %s is not possible in status %s.".formatted(action, status)));
        this.updatedAt = now;
    }

    /**
     * Static so the service can call it before loading the application: a missing comment is
     * a 400 and must win over a 404.
     */
    public static void requireCommentIfNeeded(WorkflowAction action, String comment) {
        if (action.requiresComment() && (comment == null || comment.isBlank())) {
            throw new BusinessException(ErrorCode.COMMENT_REQUIRED, "Action %s requires a comment.".formatted(action));
        }
    }

    /** The actions this user could run right now; lets the frontend show buttons without knowing the rules. */
    public Set<WorkflowAction> allowedActions(CurrentUser user) {
        var allowed = EnumSet.noneOf(WorkflowAction.class);
        for (WorkflowAction action : WorkflowAction.values()) {
            if (status.next(action).isPresent() && permissionDenial(action, user).isEmpty()) {
                allowed.add(action);
            }
        }
        return allowed;
    }

    public boolean isEditableBy(CurrentUser user) {
        return status == LoanApplicationStatus.DRAFT && isCreator(user) && user.hasRole(Role.CLERK);
    }

    private void checkPermission(WorkflowAction action, CurrentUser user) {
        permissionDenial(action, user).ifPresent(denial -> {
            throw denial;
        });
    }

    private Optional<BusinessException> permissionDenial(WorkflowAction action, CurrentUser user) {
        if (!user.hasRole(action.requiredRole())) {
            return Optional.of(new BusinessException(ErrorCode.ACCESS_DENIED,
                    "Action %s requires role %s.".formatted(action, action.requiredRole())));
        }
        if (action.creatorOnly() && !isCreator(user)) {
            return Optional.of(new BusinessException(ErrorCode.NOT_CREATOR,
                    "Only the creator can run action %s.".formatted(action)));
        }
        if (!action.creatorOnly() && isCreator(user)) {
            return Optional.of(new BusinessException(ErrorCode.FOUR_EYES_VIOLATION,
                    "The creator of an application must not run action %s.".formatted(action)));
        }
        return Optional.empty();
    }

    /**
     * Compares with the version the client last read. Hibernate's own check only covers changes
     * between loading and saving within this request.
     */
    private void checkVersion(long expectedVersion) {
        if (expectedVersion != version) {
            throw new BusinessException(ErrorCode.STALE_VERSION, "The application was changed in the meantime.");
        }
    }

    private boolean isCreator(CurrentUser user) {
        return createdBy.equals(user.username());
    }

    public UUID getId() {
        return id;
    }

    public String getApplicationNumber() {
        return applicationNumber;
    }

    public String getApplicantName() {
        return applicantName;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public int getTermMonths() {
        return termMonths;
    }

    public LoanPurpose getPurpose() {
        return purpose;
    }

    public LoanApplicationStatus getStatus() {
        return status;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public long getVersion() {
        return version;
    }
}
