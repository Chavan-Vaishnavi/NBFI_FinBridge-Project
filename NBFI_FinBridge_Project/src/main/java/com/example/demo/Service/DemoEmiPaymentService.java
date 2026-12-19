
package com.example.demo.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.DTO.DemoEmiPaymentResponse;
import com.example.demo.Entity.DemoEmiPayment;
import com.example.demo.Entity.RepaymentSchedule;
import com.example.demo.Repository.DemoEmiPaymentRepository;
import com.example.demo.Repository.RepaymentScheduleRepository;
import com.example.demo.enums.RepaymentStatus;

@Service
public class DemoEmiPaymentService {

    private static final Logger logger =
            LoggerFactory.getLogger(DemoEmiPaymentService.class);

    private static final int EMI_PAYMENT_ADVANCE_DAYS = 3;

    private final DemoEmiPaymentRepository demoPaymentRepository;
    private final RepaymentScheduleRepository scheduleRepository;
    private final EmailNotificationService emailNotificationService;
    private final NotificationService notificationService;

    public DemoEmiPaymentService(
            DemoEmiPaymentRepository demoPaymentRepository,
            RepaymentScheduleRepository scheduleRepository,
            EmailNotificationService emailNotificationService,
            NotificationService notificationService) {

        this.demoPaymentRepository = demoPaymentRepository;
        this.scheduleRepository = scheduleRepository;
        this.emailNotificationService = emailNotificationService;
        this.notificationService = notificationService;
    }

    // 1. CREATE DEMO QR PAYMENT
    @Transactional
    public DemoEmiPaymentResponse createDemoPayment(
            Long repaymentScheduleId,
            String customerEmail) {

        RepaymentSchedule schedule = scheduleRepository
                .findById(repaymentScheduleId)
                .orElseThrow(() ->
                        new RuntimeException("EMI schedule not found."));

        validateCustomerOwnership(schedule, customerEmail);
        validateEmiPaymentWindow(schedule);
        validatePayableStatus(schedule);

        BigDecimal outstanding = schedule.getTotalPayable()
                .subtract(schedule.getPaidAmount());

        if (outstanding.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException(
                    "No outstanding amount for this EMI.");
        }

        DemoEmiPayment payment = new DemoEmiPayment();

        payment.setRepaymentSchedule(schedule);

        payment.setTransactionReference(
                "DEMO-EMI-" + UUID.randomUUID()
        );

        payment.setAmount(outstanding);
        payment.setStatus("PENDING");

        demoPaymentRepository.save(payment);

        return buildResponse(
                payment,
                "Demo QR payment created. No real money will be transferred."
        );
    }

    // 2. CONFIRM SIMULATED DEMO PAYMENT
    @Transactional
    public DemoEmiPaymentResponse confirmDemoPayment(
            String transactionReference,
            String customerEmail) {

        DemoEmiPayment payment = demoPaymentRepository
                .findByTransactionReference(transactionReference)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Demo payment transaction not found."));

        if (!"PENDING".equals(payment.getStatus())) {
            throw new RuntimeException(
                    "This demo payment is not pending.");
        }

        RepaymentSchedule schedule =
                payment.getRepaymentSchedule();

        if (schedule == null) {
            throw new RuntimeException(
                    "EMI schedule not found for this transaction.");
        }

        validateCustomerOwnership(schedule, customerEmail);
        validateEmiPaymentWindow(schedule);
        validatePayableStatus(schedule);

        BigDecimal outstanding = schedule.getTotalPayable()
                .subtract(schedule.getPaidAmount());

        if (outstanding.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException(
                    "This EMI has already been fully paid.");
        }

        if (payment.getAmount().compareTo(outstanding) != 0) {
            throw new RuntimeException(
                    "Outstanding EMI amount has changed. Create a new demo payment.");
        }

        // Update EMI amount.
        BigDecimal updatedPaidAmount =
                schedule.getPaidAmount().add(payment.getAmount());

        schedule.setPaidAmount(updatedPaidAmount);
        schedule.setPaymentDate(LocalDate.now());

        boolean fullyPaid = updatedPaidAmount.compareTo(
                schedule.getTotalPayable()) >= 0;

        if (fullyPaid) {
            schedule.setStatus(RepaymentStatus.PAID);
        } else {
            schedule.setStatus(RepaymentStatus.PARTIALLY_PAID);
        }

        // Do not set razorpayPaymentId for demo payments.
        payment.setStatus("CONFIRMED");
        payment.setConfirmedAt(LocalDateTime.now());

        scheduleRepository.save(schedule);
        demoPaymentRepository.save(payment);

        sendEmiPaymentEmail(schedule, payment.getAmount());

        sendEmiPaymentNotification(
                schedule,
                payment.getAmount(),
                fullyPaid
        );

        logger.info(
                "Demo EMI payment confirmed. Reference: {}",
                transactionReference
        );

        return buildResponse(
                payment,
                "Demo payment confirmed successfully. No real money was transferred."
        );
    }

    // 3. VALIDATE CUSTOMER OWNERSHIP
    private void validateCustomerOwnership(
            RepaymentSchedule schedule,
            String customerEmail) {

        if (schedule.getLoanApplication() == null
                || schedule.getLoanApplication().getCustomer() == null
                || schedule.getLoanApplication()
                        .getCustomer().getUser() == null) {

            throw new RuntimeException(
                    "Customer information is unavailable.");
        }

        String scheduleCustomerEmail = schedule
                .getLoanApplication()
                .getCustomer()
                .getUser()
                .getEmail();

        if (scheduleCustomerEmail == null
                || customerEmail == null
                || !scheduleCustomerEmail.equalsIgnoreCase(
                        customerEmail)) {

            throw new RuntimeException(
                    "You are not authorized to pay this EMI.");
        }
    }

    // 4. VALIDATE PAYMENT WINDOW
    private void validateEmiPaymentWindow(
            RepaymentSchedule schedule) {

        LocalDate dueDate = schedule.getDueDate();

        if (dueDate == null) {
            throw new RuntimeException(
                    "EMI due date is not available.");
        }

        LocalDate paymentStartDate =
                dueDate.minusDays(EMI_PAYMENT_ADVANCE_DAYS);

        if (LocalDate.now().isBefore(paymentStartDate)) {
            throw new RuntimeException(
                    "EMI payment is not available yet. You can pay from "
                            + paymentStartDate + ".");
        }
    }

    // 5. VALIDATE EMI STATUS
    private void validatePayableStatus(
            RepaymentSchedule schedule) {

        if (schedule.getStatus() == null
                || (schedule.getStatus() != RepaymentStatus.PENDING
                && schedule.getStatus() != RepaymentStatus.OVERDUE
                && schedule.getStatus() != RepaymentStatus.PARTIALLY_PAID)) {

            throw new RuntimeException(
                    "This installment is not payable.");
        }
    }

    // 6. BUILD RESPONSE
    private DemoEmiPaymentResponse buildResponse(
            DemoEmiPayment payment,
            String message) {

        DemoEmiPaymentResponse response =
                new DemoEmiPaymentResponse();

        response.setTransactionReference(
                payment.getTransactionReference());

        response.setRepaymentScheduleId(
                payment.getRepaymentSchedule().getId());

        response.setAmount(payment.getAmount());
        response.setCurrency("INR");
        response.setStatus(payment.getStatus());
        response.setMessage(message);

        return response;
    }

    // 7. SEND PAYMENT EMAIL
    private void sendEmiPaymentEmail(
            RepaymentSchedule schedule,
            BigDecimal paymentAmount) {

        try {
            String customerEmail = schedule
                    .getLoanApplication()
                    .getCustomer()
                    .getUser()
                    .getEmail();

            if (customerEmail == null || customerEmail.isBlank()) {
                logger.warn(
                        "Customer email unavailable for schedule {}",
                        schedule.getId());
                return;
            }

            emailNotificationService.sendEmiPaymentEmail(
                    customerEmail,
                    schedule.getLoanApplication().getId(),
                    paymentAmount.toPlainString(),
                    schedule.getInstallmentNumber()
            );

        } catch (Exception e) {
            logger.error(
                    "Failed to send demo EMI payment email for schedule {}",
                    schedule.getId(),
                    e);
        }
    }

    // 8. SEND IN-APP NOTIFICATION
    private void sendEmiPaymentNotification(
            RepaymentSchedule schedule,
            BigDecimal paymentAmount,
            boolean fullyPaid) {

        try {
            String message;

            if (fullyPaid) {
                message = "Your DEMO EMI payment of ₹"
                        + paymentAmount.toPlainString()
                        + " for installment #"
                        + schedule.getInstallmentNumber()
                        + " of loan #"
                        + schedule.getLoanApplication().getId()
                        + " has been simulated successfully. "
                        + "No real money was transferred.";
            } else {
                message = "Your partial DEMO EMI payment of ₹"
                        + paymentAmount.toPlainString()
                        + " has been simulated successfully. "
                        + "No real money was transferred. Remaining amount: ₹"
                        + schedule.getTotalPayable()
                                .subtract(schedule.getPaidAmount())
                                .toPlainString();
            }

            notificationService.sendNotification(
                    schedule.getLoanApplication()
                            .getCustomer()
                            .getUser(),
                    message
            );

        } catch (Exception e) {
            logger.error(
                    "Failed to create demo EMI notification for schedule {}",
                    schedule.getId(),
                    e);
        }
    }
}
