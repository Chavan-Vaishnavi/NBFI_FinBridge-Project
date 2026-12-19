
package com.example.demo.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.Entity.Customer;
import com.example.demo.Entity.LoanApplication;
import com.example.demo.Entity.Notification;
import com.example.demo.Entity.RazorpayOrder;
import com.example.demo.Entity.RepaymentSchedule;
import com.example.demo.Entity.User;
import com.example.demo.Repository.RazorpayOrderRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class RazorpayWebhookService {

    private static final Logger logger =
            LoggerFactory.getLogger(RazorpayWebhookService.class);

    @Value("${razorpay.webhook.secret:}")
    private String webhookSecret;

    private final ObjectMapper objectMapper;
    private final RazorpayOrderRepository razorpayOrderRepository;
    private final EmailNotificationService emailNotificationService;
    private final NotificationService notificationService;

    public RazorpayWebhookService(
            ObjectMapper objectMapper,
            RazorpayOrderRepository razorpayOrderRepository,
            EmailNotificationService emailNotificationService,
            NotificationService notificationService) {

        this.objectMapper = objectMapper;
        this.razorpayOrderRepository = razorpayOrderRepository;
        this.emailNotificationService = emailNotificationService;
        this.notificationService = notificationService;
    }

    @Transactional
    public void processPaymentWebhook(
            String payload,
            String signature,
            String eventId) throws Exception {

        // 1. Verify Razorpay signature
        if (!verifySignature(payload, signature)) {
            throw new SecurityException(
                    "Invalid Razorpay webhook signature"
            );
        }

        // 2. Read webhook JSON
        JsonNode root = objectMapper.readTree(payload);

        String event = root.path("event").asText();

        logger.info(
                "Razorpay webhook received. Event: {}, Event ID: {}",
                event, eventId
        );

        // 3. Identify the event
        switch (event) {

            case "payment.captured":
                handlePaymentCaptured(root);
                break;

            case "payment.failed":
                handlePaymentFailed(root);
                break;

            default:
                logger.info(
                        "No payment handler configured for event: {}",
                        event
                );
        }
    }

    private boolean verifySignature(
            String payload,
            String receivedSignature) throws Exception {

        if (receivedSignature == null ||
                receivedSignature.isBlank() ||
                webhookSecret == null ||
                webhookSecret.isBlank()) {
            return false;
        }

        Mac mac = Mac.getInstance("HmacSHA256");

        SecretKeySpec secretKey = new SecretKeySpec(
                webhookSecret.getBytes(StandardCharsets.UTF_8),
                "HmacSHA256"
        );

        mac.init(secretKey);

        byte[] hash = mac.doFinal(
                payload.getBytes(StandardCharsets.UTF_8)
        );

        String expectedSignature = HexFormat.of().formatHex(hash);

        return MessageDigest.isEqual(
                expectedSignature.getBytes(StandardCharsets.UTF_8),
                receivedSignature.getBytes(StandardCharsets.UTF_8)
        );
    }

    private void handlePaymentCaptured(JsonNode root) {

        JsonNode payment = root
                .path("payload")
                .path("payment")
                .path("entity");

        String paymentId = payment.path("id").asText();
        long amount = payment.path("amount").asLong();
        String status = payment.path("status").asText();

        logger.info(
                "Payment captured. Payment ID: {}, Amount: {} paise, Status: {}",
                paymentId, amount, status
        );

        /*
         * Successful EMI payment processing is already handled
         * by RazorpayPaymentService.
         * Do not update the repayment schedule again here.
         */
    }

    private void handlePaymentFailed(JsonNode root) {

        JsonNode payment = root
                .path("payload")
                .path("payment")
                .path("entity");

        String paymentId = payment.path("id").asText("");
        String orderId = payment.path("order_id").asText("");
        String status = payment.path("status").asText("");

        long amountInPaise = payment.path("amount").asLong(-1);

        String failureReason = payment.path("error_description").asText("");

        if (failureReason.isBlank()) {
            failureReason = payment.path("error_reason").asText("");
        }

        if (failureReason.isBlank()) {
            failureReason = payment.path("error_code").asText("");
        }

        if (failureReason.isBlank()) {
            failureReason = "Payment could not be completed. Please try again.";
        }

        logger.warn(
                "Payment failed. Payment ID: {}, Order ID: {}, Status: {}",
                paymentId, orderId, status
        );

        // Find the corresponding FinBridge EMI order
        if (orderId == null || orderId.isBlank()) {
            logger.warn(
                    "Failed payment webhook does not contain a Razorpay order ID."
            );
            return;
        }

        RazorpayOrder razorpayOrder =
                razorpayOrderRepository
                        .findByRazorpayOrderId(orderId)
                        .orElse(null);

        if (razorpayOrder == null) {
            logger.warn(
                    "No FinBridge order found for Razorpay order ID: {}",
                    orderId
            );
            return;
        }

        // Avoid sending a failure message for an already verified order
        if (razorpayOrder.isVerified()) {
            logger.info(
                    "Order {} is already verified. Skipping failure notification.",
                    orderId
            );
            return;
        }

        RepaymentSchedule schedule =
                razorpayOrder.getRepaymentSchedule();

        if (schedule == null ||
                schedule.getLoanApplication() == null ||
                schedule.getLoanApplication().getCustomer() == null) {

            logger.error(
                    "Customer details not found for Razorpay order: {}",
                    orderId
            );
            return;
        }

        LoanApplication loanApplication =
                schedule.getLoanApplication();

        Customer customer =
                loanApplication.getCustomer();

        User user = customer.getUser();

        if (user == null) {
            logger.error(
                    "User account not found for loan application: {}",
                    loanApplication.getId()
            );
            return;
        }

        // Convert Razorpay paise into INR
        BigDecimal failedAmount;

        if (amountInPaise >= 0) {
            failedAmount = BigDecimal.valueOf(amountInPaise)
                    .movePointLeft(2)
                    .setScale(2, RoundingMode.HALF_UP);
        } else {
            failedAmount = razorpayOrder.getAmount();
        }

        String amountText = failedAmount == null
                ? "Not available"
                : "INR " + failedAmount.toPlainString();

        String loanId = String.valueOf(loanApplication.getId());

        String installmentNumber =
                String.valueOf(schedule.getInstallmentNumber());

        String reference = paymentId.isBlank()
                ? "Not available"
                : paymentId;

        String notificationMessage =
                "Your EMI payment could not be completed. "
                + "Loan Application ID: " + loanId
                + ", Installment: " + installmentNumber
                + ", Amount: " + amountText
                + ", Payment Reference: " + reference
                + ". Reason: " + failureReason
                + ". Please try again.";

        // Send in-app notification
        try {
            notificationService.sendNotification(
                    user,
                    notificationMessage
            );

            logger.info(
                    "EMI failure in-app notification sent for loan: {}",
                    loanId
            );

        } catch (Exception e) {
            logger.error(
                    "Failed to send EMI failure in-app notification for loan: {}",
                    loanId,
                    e
            );
        }

        // Send email notification
        try {
            String emailSubject =
                    "FinBridge - EMI Payment Failed";

            String emailMessage =
                    "Dear Customer,\n\n"
                    + "Your EMI payment could not be completed.\n\n"
                    + "Loan Application ID: " + loanId + "\n"
                    + "Installment Number: " + installmentNumber + "\n"
                    + "Payment Amount: " + amountText + "\n"
                    + "Payment Reference: " + reference + "\n"
                    + "Payment Status: " + status + "\n"
                    + "Failure Reason: " + failureReason + "\n\n"
                    + "Please log in to your FinBridge account "
                    + "and try making the EMI payment again.\n\n"
                    + "If the amount was deducted from your bank account, "
                    + "please contact FinBridge support before retrying.\n\n"
                    + "Regards,\n"
                    + "FinBridge Team";

            emailNotificationService.sendEmail(
                    user.getEmail(),
                    emailSubject,
                    emailMessage
            );

            logger.info(
                    "EMI failure email sent for loan: {}",
                    loanId
            );

        } catch (Exception e) {
            logger.error(
                    "Failed to send EMI failure email for loan: {}",
                    loanId,
                    e
            );
        }

        /*
         * Important:
         * Do not change RepaymentSchedule status here.
         * A failed payment attempt does not mean the EMI itself
         * is permanently failed. The customer can retry.
         */
    }
}
