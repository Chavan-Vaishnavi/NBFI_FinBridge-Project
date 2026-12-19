
package com.example.demo.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.DTO.CreateRazorpayOrderResponse;
import com.example.demo.DTO.VerifyRazorpayPaymentRequest;
import com.example.demo.Entity.Payment;
import com.example.demo.Entity.RazorpayOrder;
import com.example.demo.Entity.RepaymentSchedule;
import com.example.demo.Repository.PaymentRepository;
import com.example.demo.Repository.RazorpayOrderRepository;
import com.example.demo.Repository.RepaymentScheduleRepository;
import com.example.demo.Config.RazorpayProperties;
import com.example.demo.enums.PaymentStatus;
import com.example.demo.enums.RepaymentStatus;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

@Service
public class RazorpayPaymentService {

    private static final Logger logger =
            LoggerFactory.getLogger(RazorpayPaymentService.class);

    private static final int EMI_PAYMENT_ADVANCE_DAYS = 3;

    private final RazorpayApiClient razorpayApiClient;
    private final RazorpayProperties razorpayProperties;
    private final RazorpayOrderRepository orderRepository;
    private final RepaymentScheduleRepository scheduleRepository;
    private final PaymentRepository paymentRepository;
    private final ObjectMapper objectMapper;
    private final EmailNotificationService emailNotificationService;
    private final NotificationService notificationService;

    @Value("${app.payment.currency:INR}")
    private String currency;

    public RazorpayPaymentService(
            RazorpayApiClient razorpayApiClient,
            RazorpayProperties razorpayProperties,
            RazorpayOrderRepository orderRepository,
            RepaymentScheduleRepository scheduleRepository,
            PaymentRepository paymentRepository,
            ObjectMapper objectMapper,
            EmailNotificationService emailNotificationService,
            NotificationService notificationService) {

        this.razorpayApiClient = razorpayApiClient;
        this.razorpayProperties = razorpayProperties;
        this.orderRepository = orderRepository;
        this.scheduleRepository = scheduleRepository;
        this.paymentRepository = paymentRepository;
        this.objectMapper = objectMapper;
        this.emailNotificationService = emailNotificationService;
        this.notificationService = notificationService;
    }

    // 1. CREATE RAZORPAY ORDER
    @Transactional
    public CreateRazorpayOrderResponse createOrder(
            Long repaymentScheduleId,
            String customerEmail) {

        RepaymentSchedule schedule =
                scheduleRepository.findById(repaymentScheduleId)
                        .orElseThrow(() -> new RuntimeException(
                                "Repayment schedule not found."));

        validateCustomerOwnership(schedule, customerEmail);

        validateEmiPaymentWindow(schedule);

        if (schedule.getStatus() == null
                || (schedule.getStatus() != RepaymentStatus.PENDING
                && schedule.getStatus() != RepaymentStatus.OVERDUE
                && schedule.getStatus() != RepaymentStatus.PARTIALLY_PAID)) {

            throw new RuntimeException(
                    "This installment is not payable.");
        }

        BigDecimal amount = schedule.getTotalPayable()
                .subtract(schedule.getPaidAmount());

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException(
                    "No outstanding amount for this installment.");
        }

        long amountInPaise = amount
                .multiply(new BigDecimal("100"))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact();

        if (amountInPaise < 100) {
            throw new RuntimeException(
                    "The payment amount must be at least ₹1.");
        }

        ObjectNode request = objectMapper.createObjectNode();

        request.put("amount", amountInPaise);
        request.put("currency", currency);

        request.put(
                "receipt",
                "EMI-" + repaymentScheduleId + "-"
                        + UUID.randomUUID().toString()
                                .substring(0, 8));

        ObjectNode notes = request.putObject("notes");

        notes.put(
                "repayment_schedule_id",
                repaymentScheduleId.toString());

        JsonNode response = razorpayApiClient.post(
                "/orders", request);

        String orderId = response.path("id").asText();

        if (orderId.isBlank()) {
            throw new RuntimeException(
                    "Razorpay did not return an order ID.");
        }

        RazorpayOrder order = new RazorpayOrder();

        order.setRepaymentSchedule(schedule);
        order.setRazorpayOrderId(orderId);
        order.setAmount(amount);
        order.setCurrency(currency);
        order.setVerified(false);

        orderRepository.save(order);

        CreateRazorpayOrderResponse result =
                new CreateRazorpayOrderResponse();

        result.setOrderId(orderId);
        result.setKeyId(razorpayProperties.getKeyId());
        result.setAmount(amountInPaise);
        result.setCurrency(currency);
        result.setRepaymentScheduleId(repaymentScheduleId);

        return result;
    }

    // 2. VALIDATE THREE-DAY EMI PAYMENT WINDOW
    private void validateEmiPaymentWindow(
            RepaymentSchedule schedule) {

        LocalDate dueDate = schedule.getDueDate();

        if (dueDate == null) {
            throw new RuntimeException(
                    "EMI due date is not available.");
        }

        LocalDate paymentStartDate =
                dueDate.minusDays(EMI_PAYMENT_ADVANCE_DAYS);

        LocalDate today = LocalDate.now();

        if (today.isBefore(paymentStartDate)) {
            throw new RuntimeException(
                    "EMI payment is not available yet. "
                    + "You can pay this installment from "
                    + paymentStartDate + ".");
        }
    }

    // 3. VERIFY CUSTOMER PAYMENT
    @Transactional
    public String verifyAndCompletePayment(
            VerifyRazorpayPaymentRequest request,
            RazorpaySignatureService signatureService,
            String customerEmail) {

        RazorpayOrder order = orderRepository
                .findByRazorpayOrderId(request.getRazorpayOrderId())
                .orElseThrow(() -> new RuntimeException(
                        "Razorpay order not found."));

        if (order.getRepaymentSchedule() == null) {
            throw new RuntimeException(
                    "Repayment schedule not found for this order.");
        }

        RepaymentSchedule schedule =
                order.getRepaymentSchedule();

        validateCustomerOwnership(schedule, customerEmail);

        // Handle repeated verification safely.
        if (order.isVerified()) {

            if (request.getRazorpayPaymentId().equals(
                    order.getRazorpayPaymentId())) {

                return "Payment has already been processed.";
            }

            throw new RuntimeException(
                    "This order has already been paid.");
        }

        if (!schedule.getId().equals(
                request.getRepaymentScheduleId())) {

            throw new RuntimeException(
                    "Repayment schedule does not match this order.");
        }

        boolean validSignature =
                signatureService.verifyPaymentSignature(
                        order.getRazorpayOrderId(),
                        request.getRazorpayPaymentId(),
                        request.getRazorpaySignature());

        if (!validSignature) {
            throw new RuntimeException(
                    "Invalid Razorpay payment signature.");
        }

        JsonNode payment = razorpayApiClient.get(
                "/payments/" + request.getRazorpayPaymentId());

        validateCapturedPayment(
                order,
                payment,
                request.getRazorpayPaymentId());

        updateRepayment(
                order,
                schedule,
                request.getRazorpayPaymentId());

        return "Payment verified and repayment updated successfully.";
    }

    // 4. PROCESS RAZORPAY CAPTURED WEBHOOK
    @Transactional
    public void processCapturedWebhook(
            String orderId,
            String paymentId) {

        RazorpayOrder order = orderRepository
                .findByRazorpayOrderId(orderId)
                .orElseThrow(() -> new RuntimeException(
                        "Razorpay order not found."));

        if (order.isVerified()) {
            return;
        }

        JsonNode payment = razorpayApiClient.get(
                "/payments/" + paymentId);

        validateCapturedPayment(order, payment, paymentId);

        RepaymentSchedule schedule =
                order.getRepaymentSchedule();

        updateRepayment(order, schedule, paymentId);
    }

    // 5. VALIDATE CUSTOMER OWNERSHIP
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
                    "You are not authorized to pay this installment.");
        }
    }

    // 6. VALIDATE PAYMENT WITH RAZORPAY
    private void validateCapturedPayment(
            RazorpayOrder order,
            JsonNode payment,
            String paymentId) {

        String status = payment.path("status").asText();

        String paymentOrderId =
                payment.path("order_id").asText();

        long actualAmount =
                payment.path("amount").asLong(-1);

        long expectedAmount = order.getAmount()
                .multiply(new BigDecimal("100"))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact();

        if (!"captured".equalsIgnoreCase(status)) {
            throw new RuntimeException(
                    "Payment is not captured yet.");
        }

        if (!order.getRazorpayOrderId().equals(paymentOrderId)) {
            throw new RuntimeException(
                    "Payment does not belong to this order.");
        }

        if (actualAmount != expectedAmount) {
            throw new RuntimeException(
                    "Captured payment amount does not match.");
        }

        String existingPaymentId =
                order.getRazorpayPaymentId();

        if (existingPaymentId != null
                && !existingPaymentId.isBlank()
                && !existingPaymentId.equals(paymentId)) {

            throw new RuntimeException(
                    "A different payment is already linked to this order.");
        }
    }

    // 7. UPDATE REPAYMENT AND SAVE PAYMENT HISTORY
    private void updateRepayment(
            RazorpayOrder order,
            RepaymentSchedule schedule,
            String paymentId) {

        BigDecimal outstanding = schedule.getTotalPayable()
                .subtract(schedule.getPaidAmount());

        BigDecimal paymentAmount = order.getAmount();

        if (paymentAmount.compareTo(outstanding) > 0) {
            throw new RuntimeException(
                    "Payment exceeds outstanding EMI amount.");
        }

        if (schedule.getLoanApplication() == null) {
            throw new RuntimeException(
                    "Loan application not found for this EMI.");
        }

        if (paymentRepository.existsByTransactionId(paymentId)) {
            throw new RuntimeException(
                    "This Razorpay transaction has already been recorded.");
        }

        BigDecimal updatedPaidAmount =
                schedule.getPaidAmount().add(paymentAmount);

        schedule.setPaidAmount(updatedPaidAmount);

        schedule.setRazorpayPaymentId(paymentId);

        schedule.setPaymentDate(LocalDate.now());

        boolean fullyPaid = updatedPaidAmount.compareTo(
                schedule.getTotalPayable()) >= 0;

        if (fullyPaid) {
            schedule.setStatus(RepaymentStatus.PAID);
        } else {
            schedule.setStatus(RepaymentStatus.PARTIALLY_PAID);
        }

        order.setRazorpayPaymentId(paymentId);
        order.setVerified(true);
        order.setVerifiedAt(LocalDateTime.now());

        // Create successful payment history record.
        Payment payment = new Payment();

        payment.setLoanApplication(
                schedule.getLoanApplication());

        payment.setAmount(paymentAmount);

        payment.setStatus(PaymentStatus.SUCCESS);

        payment.setTransactionId(paymentId);

        payment.setPaymentDate(LocalDateTime.now());

        paymentRepository.save(payment);

        scheduleRepository.save(schedule);

        orderRepository.save(order);

        logger.info(
                "Payment record saved successfully. Transaction ID: {}",
                paymentId);

        sendEmiPaymentEmail(schedule, paymentAmount);

        sendEmiPaymentNotification(
                schedule,
                paymentAmount,
                fullyPaid);
    }

    // 8. SEND EMI PAYMENT CONFIRMATION EMAIL
    private void sendEmiPaymentEmail(
            RepaymentSchedule schedule,
            BigDecimal paymentAmount) {

        try {

            if (schedule.getLoanApplication() == null
                    || schedule.getLoanApplication().getCustomer() == null
                    || schedule.getLoanApplication()
                            .getCustomer().getUser() == null) {

                logger.warn(
                        "Customer unavailable for schedule {}",
                        schedule.getId());

                return;
            }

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

            logger.info(
                    "EMI payment email sent for schedule {}",
                    schedule.getId());

        } catch (Exception e) {

            logger.error(
                    "Failed to send EMI payment email for schedule {}",
                    schedule.getId(),
                    e);
        }
    }

    // 9. SEND EMI PAYMENT IN-APP NOTIFICATION
    private void sendEmiPaymentNotification(
            RepaymentSchedule schedule,
            BigDecimal paymentAmount,
            boolean fullyPaid) {

        try {

            if (schedule.getLoanApplication() == null
                    || schedule.getLoanApplication().getCustomer() == null
                    || schedule.getLoanApplication()
                            .getCustomer().getUser() == null) {

                logger.warn(
                        "Customer unavailable for EMI notification. Schedule ID: {}",
                        schedule.getId());

                return;
            }

            String message;

            if (fullyPaid) {

                message = "Your EMI payment of ₹"
                        + paymentAmount.toPlainString()
                        + " for installment #"
                        + schedule.getInstallmentNumber()
                        + " of loan #"
                        + schedule.getLoanApplication().getId()
                        + " has been received successfully. "
                        + "This installment is fully paid.";

            } else {

                message = "Your partial EMI payment of ₹"
                        + paymentAmount.toPlainString()
                        + " for installment #"
                        + schedule.getInstallmentNumber()
                        + " of loan #"
                        + schedule.getLoanApplication().getId()
                        + " has been received successfully. "
                        + "Remaining amount: ₹"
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

            logger.info(
                    "EMI in-app notification saved for schedule {}",
                    schedule.getId());

        } catch (Exception e) {

            logger.error(
                    "Failed to create EMI notification for schedule {}",
                    schedule.getId(),
                    e);
        }
    }
}
