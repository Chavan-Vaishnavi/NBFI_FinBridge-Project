
package com.example.demo.Service;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.DTO.RepaymentScheduleResponse;
import com.example.demo.Entity.LoanApplication;
import com.example.demo.Entity.RepaymentSchedule;
import com.example.demo.Repository.LoanDisbursementRepository;
import com.example.demo.Repository.LoanApplicationRepository;
import com.example.demo.Repository.RepaymentScheduleRepository;
import com.example.demo.enums.RepaymentStatus;

@Service
public class RepaymentScheduleService {

    private final RepaymentScheduleRepository repaymentRepository;
    private final LoanApplicationRepository loanRepository;
    private final LoanDisbursementRepository disbursementRepository;

    public RepaymentScheduleService(
            RepaymentScheduleRepository repaymentRepository,
            LoanApplicationRepository loanRepository,
            LoanDisbursementRepository disbursementRepository) {

        this.repaymentRepository = repaymentRepository;
        this.loanRepository = loanRepository;
        this.disbursementRepository = disbursementRepository;
    }

    @Transactional
    public List<RepaymentSchedule> generateSchedule(
            Long loanId,
            LocalDate firstDueDate) {

        LoanApplication loan = loanRepository.findById(loanId)
                .orElseThrow(() ->
                        new RuntimeException("Loan application not found"));

        if (repaymentRepository.existsByLoanApplication_Id(loanId)) {
            return repaymentRepository
                    .findByLoanApplication_IdOrderByInstallmentNumberAsc(
                            loanId);
        }

        var disbursement = disbursementRepository
                .findByLoanApplication_Id(loanId)
                .orElseThrow(() ->
                        new RuntimeException("Disbursement record not found"));

        BigDecimal principal = disbursement.getDisbursedAmount();
        Integer tenure = loan.getLoanTenure();
        BigDecimal annualRate = loan.getAnnualInterestRate();

        if (principal == null || principal.signum() <= 0
                || tenure == null || tenure <= 0
                || annualRate == null || annualRate.signum() < 0
                || firstDueDate == null) {

            throw new RuntimeException(
                    "Invalid loan repayment details");
        }

        BigDecimal monthlyRate = annualRate.divide(
                BigDecimal.valueOf(1200),
                12,
                RoundingMode.HALF_UP
        );

        BigDecimal emi = calculateEmi(
                principal, monthlyRate, tenure);

        BigDecimal outstanding = principal;

        List<RepaymentSchedule> schedules = new ArrayList<>();

        for (int i = 1; i <= tenure; i++) {

            BigDecimal interest = outstanding
                    .multiply(monthlyRate)
                    .setScale(2, RoundingMode.HALF_UP);

            BigDecimal principalPart = emi.subtract(interest)
                    .setScale(2, RoundingMode.HALF_UP);

            if (i == tenure
                    || principalPart.compareTo(outstanding) > 0) {
                principalPart = outstanding;
            }

            BigDecimal actualEmi = principalPart.add(interest)
                    .setScale(2, RoundingMode.HALF_UP);

            outstanding = outstanding.subtract(principalPart)
                    .setScale(2, RoundingMode.HALF_UP);

            RepaymentSchedule schedule = new RepaymentSchedule();

            schedule.setLoanApplication(loan);
            schedule.setInstallmentNumber(i);
            schedule.setDueDate(firstDueDate.plusMonths(i - 1L));
            schedule.setPrincipalAmount(principalPart);
            schedule.setInterestAmount(interest);
            schedule.setEmiAmount(actualEmi);
            schedule.setLateFee(BigDecimal.ZERO);
            schedule.setPaidAmount(BigDecimal.ZERO);
            schedule.setTotalPayable(actualEmi);
            schedule.setStatus(RepaymentStatus.PENDING);

            schedules.add(schedule);
        }

        return repaymentRepository.saveAll(schedules);
    }

    private BigDecimal calculateEmi(
            BigDecimal principal,
            BigDecimal monthlyRate,
            int months) {

        if (monthlyRate.signum() == 0) {
            return principal.divide(
                    BigDecimal.valueOf(months),
                    2,
                    RoundingMode.HALF_UP
            );
        }

        double rate = monthlyRate.doubleValue();
        double power = Math.pow(1 + rate, months);

        BigDecimal numerator = principal.multiply(monthlyRate)
                .multiply(BigDecimal.valueOf(power));

        BigDecimal denominator = BigDecimal.valueOf(power - 1);

        return numerator.divide(
                denominator,
                2,
                RoundingMode.HALF_UP
        );
    }

    @Transactional(readOnly = true)
    public List<RepaymentScheduleResponse> getSchedule(Long loanId) {

        List<RepaymentSchedule> schedules = repaymentRepository
                .findByLoanApplication_IdOrderByInstallmentNumberAsc(
                        loanId);

        return schedules.stream()
                .map(this::convertToResponse)
                .toList();
    }

    // NEW: Get schedules for all assigned loans
    @Transactional(readOnly = true)
    public List<RepaymentScheduleResponse> getSchedulesForLoans(
            List<LoanApplication> loans) {

        if (loans == null || loans.isEmpty()) {
            return List.of();
        }

        List<RepaymentScheduleResponse> result = new ArrayList<>();

        for (LoanApplication loan : loans) {

            List<RepaymentSchedule> schedules =
                    repaymentRepository
                            .findByLoanApplication_IdOrderByInstallmentNumberAsc(
                                    loan.getId());

            for (RepaymentSchedule schedule : schedules) {
                result.add(convertToResponse(schedule));
            }
        }

        return result;
    }

    private RepaymentScheduleResponse convertToResponse(
            RepaymentSchedule schedule) {

        RepaymentScheduleResponse response =
                new RepaymentScheduleResponse();

        response.setId(schedule.getId());
        response.setLoanId(schedule.getLoanApplication().getId());
        response.setInstallmentNumber(schedule.getInstallmentNumber());
        response.setDueDate(schedule.getDueDate());
        response.setPrincipalAmount(schedule.getPrincipalAmount());
        response.setInterestAmount(schedule.getInterestAmount());
        response.setEmiAmount(schedule.getEmiAmount());
        response.setLateFee(schedule.getLateFee());
        response.setPaidAmount(schedule.getPaidAmount());
        response.setTotalPayable(schedule.getTotalPayable());
        response.setStatus(schedule.getStatus());

        return response;
    }

    public BigDecimal calculateEmiForPreview(
            BigDecimal principal,
            BigDecimal annualRate,
            int months) {

        if (principal == null || annualRate == null || months <= 0) {
            throw new IllegalArgumentException("Invalid EMI inputs");
        }

        BigDecimal monthlyRate = annualRate.divide(
                BigDecimal.valueOf(1200),
                MathContext.DECIMAL64
        );

        return calculateEmi(principal, monthlyRate, months);
    }
}