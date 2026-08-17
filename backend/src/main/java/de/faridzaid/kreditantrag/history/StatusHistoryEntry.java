package de.faridzaid.kreditantrag.history;

import de.faridzaid.kreditantrag.loanapplication.LoanApplicationStatus;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.Immutable;

/**
 * One status change. {@link Immutable} makes Hibernate ignore any modification, so entries can
 * only be added. The application is referenced by id only: the history is always loaded for one
 * known application, so an association would add nothing but lazy-loading pitfalls.
 */
@Entity
@Immutable
@Table(name = "status_history")
public class StatusHistoryEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID loanApplicationId;

    /** {@code null} for the entry written on creation. */
    @Enumerated(EnumType.STRING)
    private LoanApplicationStatus fromStatus;

    @Enumerated(EnumType.STRING)
    private LoanApplicationStatus toStatus;

    private String changedBy;

    private Instant changedAt;

    private String comment;

    protected StatusHistoryEntry() {
        // for JPA
    }

    public StatusHistoryEntry(UUID loanApplicationId, LoanApplicationStatus fromStatus, LoanApplicationStatus toStatus,
                              String changedBy, Instant changedAt, String comment) {
        this.loanApplicationId = loanApplicationId;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.changedBy = changedBy;
        this.changedAt = changedAt;
        this.comment = comment;
    }

    public UUID getId() {
        return id;
    }

    public UUID getLoanApplicationId() {
        return loanApplicationId;
    }

    public LoanApplicationStatus getFromStatus() {
        return fromStatus;
    }

    public LoanApplicationStatus getToStatus() {
        return toStatus;
    }

    public String getChangedBy() {
        return changedBy;
    }

    public Instant getChangedAt() {
        return changedAt;
    }

    public String getComment() {
        return comment;
    }
}
