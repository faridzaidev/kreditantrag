package de.faridzaid.kreditantrag.loanapplication;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface LoanApplicationRepository extends JpaRepository<LoanApplication, UUID> {

    Page<LoanApplication> findByStatus(LoanApplicationStatus status, Pageable pageable);

    /** A database sequence keeps numbers unique even with several application instances. */
    @Query(value = "SELECT nextval('loan_application_number_seq')", nativeQuery = true)
    long nextApplicationNumber();
}
