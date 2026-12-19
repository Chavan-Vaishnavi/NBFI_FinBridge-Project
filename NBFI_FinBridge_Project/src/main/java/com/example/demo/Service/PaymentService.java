
package com.example.demo.Service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.example.demo.Entity.Payment;
import com.example.demo.enums.LoanStatus;
import com.example.demo.enums.PaymentStatus;
import com.example.demo.Repository.LoanApplicationRepository;
import com.example.demo.Repository.PaymentRepository;

@Service
public class PaymentService {

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private LoanApplicationRepository loanRepository;

    // Create a pending payment record
    public Payment createPayment(Payment payment) {

        Long loanId = payment.getLoanApplication().getId();

        var loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new RuntimeException("Loan not found"));

        if (loan.getStatus() != LoanStatus.DISBURSED) {
            throw new RuntimeException("Loan has not been disbursed");
        }

        payment.setStatus(PaymentStatus.PENDING);
        payment.setPaymentDate(null);

        return paymentRepository.save(payment);
    }

    public List<Payment> getPaymentsByLoanId(Long loanId) {

        return paymentRepository.findByLoanApplicationId(loanId);
    }

    public List<Payment> getAllPayments() {

        return paymentRepository.findAll();
    }

    public List<Payment> getPaymentsByStatus(PaymentStatus status) {

        return paymentRepository.findByStatus(status);
    }
}
