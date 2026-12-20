
package com.example.demo.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.demo.Entity.RepaymentSchedule;
import com.example.demo.enums.RepaymentStatus;

@Repository
public interface RepaymentScheduleRepository
        extends JpaRepository<RepaymentSchedule, Long> {

    List<RepaymentSchedule>
    findByLoanApplication_IdOrderByInstallmentNumberAsc(Long loanId);

    Optional<RepaymentSchedule> findByIdAndLoanApplication_Id(
            Long id, Long loanId);

    boolean existsByLoanApplication_Id(Long loanId);

    List<RepaymentSchedule> findByStatus(RepaymentStatus status);

    boolean existsByRazorpayPaymentId(String razorpayPaymentId);

    // New: Find installments due within a date range
    List<RepaymentSchedule> findByDueDateBetweenAndStatusIn(
            LocalDate startDate,
            LocalDate endDate,
            List<RepaymentStatus> statuses
    );
}
