package com.example.demo.Service;

import java.util.List;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.Entity.Payment;
import com.example.demo.Entity.RazorpayOrder;
import com.example.demo.Repository.PaymentRepository;
import com.example.demo.Repository.RazorpayOrderRepository;
import com.example.demo.enums.PaymentStatus;

@Component
public class RazorpayPaymentHistorySync implements ApplicationRunner {

    private final RazorpayOrderRepository razorpayOrderRepository;
    private final PaymentRepository paymentRepository;

    public RazorpayPaymentHistorySync(
            RazorpayOrderRepository razorpayOrderRepository,
            PaymentRepository paymentRepository) {

        this.razorpayOrderRepository = razorpayOrderRepository;
        this.paymentRepository = paymentRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {

        List<RazorpayOrder> verifiedOrders =
                razorpayOrderRepository
                    .findByVerifiedTrueAndRazorpayPaymentIdIsNotNull();

        int insertedCount = 0;

        for (RazorpayOrder order : verifiedOrders) {

            String paymentId = order.getRazorpayPaymentId();

            // Avoid duplicate payment records.
            if (paymentRepository.existsByTransactionId(paymentId)) {
                continue;
            }

            Payment payment = new Payment();

            payment.setLoanApplication(
                order.getRepaymentSchedule().getLoanApplication()
            );

            payment.setAmount(order.getAmount());

            payment.setStatus(PaymentStatus.SUCCESS);

            payment.setTransactionId(paymentId);

            payment.setPaymentDate(
                order.getVerifiedAt() != null
                    ? order.getVerifiedAt()
                    : order.getCreatedAt()
            );

            paymentRepository.save(payment);

            insertedCount++;
        }

        System.out.println(
            "FinBridge Payment History Sync: "
            + insertedCount
            + " historical payments inserted."
        );
    }
}