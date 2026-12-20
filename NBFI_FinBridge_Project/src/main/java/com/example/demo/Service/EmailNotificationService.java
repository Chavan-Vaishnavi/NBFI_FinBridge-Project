
package com.example.demo.Service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailNotificationService {

    private final JavaMailSender mailSender;

    @Value("${app.mail.from:}")
    private String fromEmail;

    public EmailNotificationService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    // Send a general email
    public void sendEmail(
            String to,
            String subject,
            String message) {

        if (to == null || to.isBlank()) {
            throw new IllegalArgumentException(
                    "Recipient email is required");
        }

        if (fromEmail == null || fromEmail.isBlank()) {
            throw new IllegalStateException(
                    "Sender email is not configured");
        }

        SimpleMailMessage email = new SimpleMailMessage();
        email.setFrom(fromEmail);
        email.setTo(to);
        email.setSubject(subject);
        email.setText(message);

        mailSender.send(email);
    }

    // Loan application status notification
    public void sendLoanStatusEmail(
            String customerEmail,
            Long loanId,
            String status,
            String remarks) {

        String subject = "FinBridge - Loan Application Update";

        String message =
                "Dear Customer,\n\n"
                + "Your FinBridge loan application has been updated.\n\n"
                + "Loan Application ID: " + loanId + "\n"
                + "Current Status: " + status + "\n"
                + "Remarks: "
                + (remarks == null || remarks.isBlank()
                        ? "No additional remarks."
                        : remarks)
                + "\n\n"
                + "Please log in to your FinBridge account "
                + "for more details.\n\n"
                + "Regards,\nFinBridge Team";

        sendEmail(customerEmail, subject, message);
    }

    // Successful loan disbursement notification
    public void sendDisbursementEmail(
            String customerEmail,
            Long loanId,
            String amount,
            String utr) {

        String subject = "FinBridge - Loan Amount Disbursed";

        String message =
                "Dear Customer,\n\n"
                + "Your loan disbursement has been successfully processed.\n\n"
                + "Loan Application ID: " + loanId + "\n"
                + "Disbursed Amount: " + amount + "\n"
                + "Transaction Reference: "
                + (utr == null || utr.isBlank()
                        ? "Not available" : utr)
                + "\n\n"
                + "Please log in to your FinBridge account "
                + "to view your repayment schedule.\n\n"
                + "Regards,\nFinBridge Team";

        sendEmail(customerEmail, subject, message);
    }

    // Successful EMI payment notification
    public void sendEmiPaymentEmail(
            String customerEmail,
            Long loanId,
            String amount,
            Integer installmentNumber) {

        String subject = "FinBridge - EMI Payment Successful";

        String message =
                "Dear Customer,\n\n"
                + "Your EMI payment has been successfully verified.\n\n"
                + "Loan Application ID: " + loanId + "\n"
                + "Installment Number: " + installmentNumber + "\n"
                + "Paid Amount: " + amount + "\n\n"
                + "Thank you for your payment.\n\n"
                + "Regards,\nFinBridge Team";

        sendEmail(customerEmail, subject, message);
    }

    // Failed EMI payment notification
    public void sendEmiPaymentFailedEmail(
            String customerEmail,
            Long loanId,
            String amount,
            Integer installmentNumber,
            String paymentReference,
            String failureReason) {

        String subject = "FinBridge - EMI Payment Failed";

        String message =
                "Dear Customer,\n\n"
                + "We regret to inform you that your EMI payment "
                + "could not be completed.\n\n"
                + "Loan Application ID: " + loanId + "\n"
                + "Installment Number: " + installmentNumber + "\n"
                + "Attempted Amount: " + amount + "\n"
                + "Payment Reference: "
                + (paymentReference == null
                        || paymentReference.isBlank()
                        ? "Not available" : paymentReference)
                + "\n"
                + "Failure Reason: "
                + (failureReason == null
                        || failureReason.isBlank()
                        ? "Payment was unsuccessful. Please try again."
                        : failureReason)
                + "\n\n"
                + "Please log in to your FinBridge account "
                + "and retry your EMI payment.\n\n"
                + "If the amount was deducted from your bank account, "
                + "please avoid making another payment until the "
                + "transaction is checked.\n\n"
                + "Regards,\nFinBridge Team";

        sendEmail(customerEmail, subject, message);
    }

    // NEW: Upcoming EMI reminder email
    public void sendEmiReminderEmail(
            String customerEmail,
            Long loanId,
            Integer installmentNumber,
            String outstandingAmount,
            String dueDate,
            String payNowUrl) {

        String subject =
                "FinBridge - Upcoming EMI Payment Reminder";

        String message =
                "Dear Customer,\n\n"
                + "This is a reminder that your EMI payment "
                + "is approaching.\n\n"
                + "Loan Application ID: " + loanId + "\n"
                + "Installment Number: " + installmentNumber + "\n"
                + "Outstanding Amount: ₹" + outstandingAmount + "\n"
                + "EMI Due Date: " + dueDate + "\n\n"
                + "Please make your EMI payment before the due date.\n\n"
                + "PAY NOW:\n"
                + payNowUrl + "\n\n"
                + "Please log in to your FinBridge account "
                + "to complete your payment securely.\n\n"
                + "Regards,\nFinBridge Team";

        sendEmail(customerEmail, subject, message);
    }
}
