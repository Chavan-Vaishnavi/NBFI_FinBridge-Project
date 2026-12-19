package com.example.demo.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.Entity.RepaymentSchedule;
import com.example.demo.Repository.RepaymentScheduleRepository;
import com.example.demo.enums.RepaymentStatus;

@Service
public class LateFeeService {

    private final RepaymentScheduleRepository repository;

    @Value("${app.repayment.late-fee-enabled:true}")
    private boolean lateFeeEnabled;

    @Value("${app.repayment.grace-period-days:5}")
    private int gracePeriodDays;

    @Value("${app.repayment.late-fee-fixed:100.00}")
    private BigDecimal fixedLateFee;

    public LateFeeService(RepaymentScheduleRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void processOverdueInstallments() {

        if (!lateFeeEnabled) {
            return;
        }

        LocalDate today = LocalDate.now();

        List<RepaymentSchedule> schedules =
                repository.findByStatus(RepaymentStatus.PENDING);

        for (RepaymentSchedule current : schedules) {

            LocalDate penaltyDate =
                    current.getDueDate().plusDays(gracePeriodDays);

            if (!today.isAfter(penaltyDate)) {
                continue;
            }

            current.setStatus(RepaymentStatus.OVERDUE);

            if (current.getLateFee().signum() == 0) {

                current.setLateFee(fixedLateFee);

                current.setTotalPayable(
                        current.getEmiAmount().add(fixedLateFee)
                );

                carryFeeToNextInstallment(current);
            }

            repository.save(current);
        }
    }

    private void carryFeeToNextInstallment(
            RepaymentSchedule overdue) {

        Long loanId = overdue.getLoanApplication().getId();

        List<RepaymentSchedule> schedules = repository
                .findByLoanApplication_IdOrderByInstallmentNumberAsc(loanId);

        for (RepaymentSchedule next : schedules) {

            if (next.getInstallmentNumber()
                    > overdue.getInstallmentNumber()
                    && next.getStatus() == RepaymentStatus.PENDING) {

                next.setLateFee(
                        next.getLateFee().add(overdue.getLateFee())
                );

                next.setTotalPayable(
                        next.getEmiAmount().add(next.getLateFee())
                );

                repository.save(next);

                return;
            }
        }
    }
}