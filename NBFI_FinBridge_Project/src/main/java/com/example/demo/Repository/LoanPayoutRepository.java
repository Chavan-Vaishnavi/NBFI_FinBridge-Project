package com.example.demo.Repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.demo.Entity.LoanPayout;

@Repository
public interface LoanPayoutRepository
        extends JpaRepository<LoanPayout, Long> {

    List<LoanPayout> findByLoanApplication_IdOrderByCreatedAtDesc(
            Long loanId);

    Optional<LoanPayout> findByRazorpayPayoutId(String payoutId);

    Optional<LoanPayout> findByIdempotencyKey(String idempotencyKey);

    boolean existsByLoanApplication_IdAndStatusIn(
            Long loanId,
            List<com.example.demo.enums.PayoutStatus> statuses);
}