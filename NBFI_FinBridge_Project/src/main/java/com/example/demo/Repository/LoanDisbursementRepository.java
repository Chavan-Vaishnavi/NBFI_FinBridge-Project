
package com.example.demo.Repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.demo.Entity.LoanDisbursement;

public interface LoanDisbursementRepository
        extends JpaRepository<LoanDisbursement, Long> {

    Optional<LoanDisbursement> findByLoanApplication_Id(Long loanId);

    boolean existsByLoanApplication_Id(Long loanId);

    boolean existsByBankTransactionReferenceIgnoreCase(String reference);
}
