package de.faridzaid.kreditantrag.history;

import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.Repository;

/** Extends the bare {@link Repository} so that no update or delete methods exist. */
public interface StatusHistoryRepository extends Repository<StatusHistoryEntry, UUID> {

    StatusHistoryEntry save(StatusHistoryEntry entry);

    List<StatusHistoryEntry> findByLoanApplicationIdOrderByChangedAtAsc(UUID loanApplicationId);
}
