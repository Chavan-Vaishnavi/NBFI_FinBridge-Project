
package com.example.demo.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.Entity.CustomerBankAccount;
import com.example.demo.Entity.LoanApplication;
import com.example.demo.Entity.LoanDisbursement;
import com.example.demo.Entity.LoanPayout;
import com.example.demo.Repository.CustomerBankAccountRepository;
import com.example.demo.Repository.LoanApplicationRepository;
import com.example.demo.Repository.LoanDisbursementRepository;
import com.example.demo.Repository.LoanPayoutRepository;
import com.example.demo.enums.LoanStatus;
import com.example.demo.enums.PayoutStatus;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

@Service
public class RazorpayPayoutService {

    private static final Logger logger =
            LoggerFactory.getLogger(RazorpayPayoutService.class);

    private final RazorpayApiClient apiClient;
    private final ObjectMapper mapper;
    private final LoanApplicationRepository loanRepository;
    private final CustomerBankAccountRepository bankRepository;
    private final LoanPayoutRepository payoutRepository;
    private final LoanDisbursementRepository disbursementRepository;
    private final RepaymentScheduleService repaymentScheduleService;
    private final EmailNotificationService emailNotificationService;
    private final NotificationService notificationService;

    @Value("${razorpayx.account-number:}")
    private String sourceAccountNumber;

    @Value("${razorpayx.payout-mode:IMPS}")
    private String payoutMode;

    @Value("${razorpayx.payout-purpose:loan}")
    private String payoutPurpose;

    @Value("${finbridge.payout.mock-enabled:false}")
    private boolean mockPayoutEnabled;

    public RazorpayPayoutService(
            RazorpayApiClient apiClient,
            ObjectMapper mapper,
            LoanApplicationRepository loanRepository,
            CustomerBankAccountRepository bankRepository,
            LoanPayoutRepository payoutRepository,
            LoanDisbursementRepository disbursementRepository,
            RepaymentScheduleService repaymentScheduleService,
            EmailNotificationService emailNotificationService,
            NotificationService notificationService) {

        this.apiClient = apiClient;
        this.mapper = mapper;
        this.loanRepository = loanRepository;
        this.bankRepository = bankRepository;
        this.payoutRepository = payoutRepository;
        this.disbursementRepository = disbursementRepository;
        this.repaymentScheduleService = repaymentScheduleService;
        this.emailNotificationService = emailNotificationService;
        this.notificationService = notificationService;
    }

    // =====================================================
    // 1. INITIATE LOAN PAYOUT
    // =====================================================

    @Transactional
    public String initiateLoanPayout(
            Long loanId,
            LocalDate disbursementDate,
            LocalDate firstEmiDueDate) {

        LoanApplication loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new RuntimeException(
                        "Loan application not found."));

        if (loan.getStatus() != LoanStatus.DISBURSEMENT_PENDING) {
            throw new RuntimeException(
                    "Loan is not pending for disbursement.");
        }

        if (disbursementDate == null
                || firstEmiDueDate == null
                || !firstEmiDueDate.isAfter(disbursementDate)) {

            throw new RuntimeException(
                    "First EMI due date must be after disbursement date.");
        }

        if (disbursementRepository.existsByLoanApplication_Id(loanId)) {
            throw new RuntimeException(
                    "This loan has already been disbursed.");
        }

        Long customerId = loan.getCustomer().getId();

        CustomerBankAccount bank = bankRepository
                .findByCustomer_Id(customerId)
                .orElseThrow(() -> new RuntimeException(
                        "Customer bank account not found."));

        // Validate bank verification according to payout mode.

        if (mockPayoutEnabled) {

            if (!"TEST_VERIFIED".equalsIgnoreCase(
                    bank.getVerificationStatus())) {

                throw new RuntimeException(
                        "Mock payout requires TEST_VERIFIED bank account.");
            }

        } else {

            if (!"VERIFIED".equalsIgnoreCase(
                    bank.getVerificationStatus())) {

                throw new RuntimeException(
                        "Customer bank account is not actually verified.");
            }
        }

        BigDecimal amount = loan.getLoanAmount();

        if (amount == null
                || amount.compareTo(BigDecimal.ZERO) <= 0) {

            throw new RuntimeException("Invalid loan amount.");
        }

        if (payoutRepository.existsByLoanApplication_IdAndStatusIn(
                loanId,
                List.of(
                        PayoutStatus.CREATED,
                        PayoutStatus.PENDING,
                        PayoutStatus.PROCESSING))) {

            throw new RuntimeException(
                    "A payout is already pending for this loan.");
        }

        // =================================================
        // DEVELOPMENT-ONLY MOCK PAYOUT
        // =================================================

        if (mockPayoutEnabled) {

            String mockPayoutId =
                    "MOCK-PAYOUT-" + UUID.randomUUID();

            String mockUtr =
                    "MOCK-UTR-" + UUID.randomUUID()
                            .toString()
                            .substring(0, 12);

            LoanPayout mockPayout = new LoanPayout();

            mockPayout.setLoanApplication(loan);
            mockPayout.setAmount(amount);
            mockPayout.setRazorpayPayoutId(mockPayoutId);
            mockPayout.setIdempotencyKey(UUID.randomUUID().toString());
            mockPayout.setReferenceId("MOCK-LOAN-" + loanId);
            mockPayout.setDisbursementDate(disbursementDate);
            mockPayout.setFirstEmiDueDate(firstEmiDueDate);
            mockPayout.setUtr(mockUtr);
            mockPayout.setStatus(PayoutStatus.PROCESSED);

            payoutRepository.save(mockPayout);

            // Reuse the existing successful payout workflow.

            processPayoutWebhook(
                    mockPayoutId,
                    "processed",
                    mockUtr
            );

            logger.info(
                    "MOCK PAYOUT COMPLETED. Loan ID: {}, Reference: {}",
                    loanId,
                    mockPayoutId
            );

            return "MOCK PAYOUT SUCCESSFUL. "
                    + "No real money was transferred. "
                    + "Mock payout reference: " + mockPayoutId;
        }

        // =================================================
        // REAL RAZORPAYX PAYOUT
        // =================================================

        if (sourceAccountNumber == null
                || sourceAccountNumber.isBlank()) {

            throw new RuntimeException(
                    "RazorpayX source account is not configured.");
        }

        String fundAccountId = bank.getRazorpayFundAccountId();

        if (fundAccountId == null || fundAccountId.isBlank()) {
            fundAccountId = createFundAccount(loan, bank);
        }

        String idempotencyKey = UUID.randomUUID().toString();

        long amountInPaise = amount
                .multiply(new BigDecimal("100"))
                .setScale(0, RoundingMode.UNNECESSARY)
                .longValueExact();

        ObjectNode body = mapper.createObjectNode();

        body.put("account_number", sourceAccountNumber);
        body.put("fund_account_id", fundAccountId);
        body.put("amount", amountInPaise);
        body.put("currency", "INR");
        body.put("mode", payoutMode);
        body.put("purpose", payoutPurpose);
        body.put("queue_if_low_balance", true);
        body.put("reference_id", "LOAN-" + loanId);
        body.put("narration", "FinBridge Loan Disbursement");

        ObjectNode notes = body.putObject("notes");
        notes.put("loan_id", loanId.toString());

        JsonNode response = apiClient.postWithHeader(
                "/payouts",
                body,
                "X-Payout-Idempotency",
                idempotencyKey);

        String payoutId = response.path("id").asText();

        if (payoutId.isBlank()) {
            throw new RuntimeException(
                    "Razorpay did not return a payout ID.");
        }

        LoanPayout payout = new LoanPayout();

        payout.setLoanApplication(loan);
        payout.setAmount(amount);
        payout.setRazorpayPayoutId(payoutId);
        payout.setIdempotencyKey(idempotencyKey);
        payout.setReferenceId("LOAN-" + loanId);
        payout.setDisbursementDate(disbursementDate);
        payout.setFirstEmiDueDate(firstEmiDueDate);
        payout.setStatus(
                mapPayoutStatus(response.path("status").asText()));

        payoutRepository.save(payout);

        return "Payout initiated successfully. Razorpay payout ID: "
                + payoutId;
    }

    // =====================================================
    // 2. CREATE RAZORPAY CONTACT AND FUND ACCOUNT
    // =====================================================

    private String createFundAccount(
            LoanApplication loan,
            CustomerBankAccount bank) {

        String email = loan.getCustomer()
                .getUser().getEmail();

        String contactId = bank.getRazorpayContactId();

        if (contactId == null || contactId.isBlank()) {

            ObjectNode contact = mapper.createObjectNode();

            contact.put("name", bank.getAccountHolderName());
            contact.put("email", email);
            contact.put("type", "customer");
            contact.put(
                    "reference_id",
                    "CUSTOMER-" + loan.getCustomer().getId());

            JsonNode contactResponse =
                    apiClient.post("/contacts", contact);

            contactId = contactResponse.path("id").asText();

            if (contactId.isBlank()) {
                throw new RuntimeException(
                        "Unable to create Razorpay contact.");
            }

            bank.setRazorpayContactId(contactId);
        }

        ObjectNode fundAccount = mapper.createObjectNode();

        fundAccount.put("contact_id", contactId);
        fundAccount.put("account_type", "bank_account");

        ObjectNode bankDetails =
                fundAccount.putObject("bank_account");

        bankDetails.put("name", bank.getAccountHolderName());
        bankDetails.put("ifsc", bank.getIfscCode());
        bankDetails.put("account_number", bank.getAccountNumber());

        JsonNode fundResponse =
                apiClient.post("/fund_accounts", fundAccount);

        String fundAccountId =
                fundResponse.path("id").asText();

        if (fundAccountId.isBlank()) {
            throw new RuntimeException(
                    "Unable to create Razorpay fund account.");
        }

        bank.setRazorpayFundAccountId(fundAccountId);
        bankRepository.save(bank);

        return fundAccountId;
    }

    // =====================================================
    // 3. PROCESS PAYOUT WEBHOOK
    // =====================================================

    @Transactional
    public void processPayoutWebhook(
            String payoutId,
            String eventStatus,
            String eventUtr) {

        LoanPayout payout = payoutRepository
                .findByRazorpayPayoutId(payoutId)
                .orElseThrow(() -> new RuntimeException(
                        "FinBridge payout record not found."));

        PayoutStatus status = mapPayoutStatus(eventStatus);

        payout.setStatus(status);

        if (eventUtr != null && !eventUtr.isBlank()) {
            payout.setUtr(eventUtr);
        }

        payoutRepository.save(payout);

        if (status == PayoutStatus.FAILED
                || status == PayoutStatus.REVERSED
                || status == PayoutStatus.CANCELLED) {

            logger.warn(
                    "Loan payout {} ended with status {}",
                    payoutId,
                    status);

            return;
        }

        if (status != PayoutStatus.PROCESSED) {
            return;
        }

        Long loanId = payout.getLoanApplication().getId();

        if (disbursementRepository.existsByLoanApplication_Id(loanId)) {

            logger.info(
                    "Disbursement already recorded for loan {}",
                    loanId);

            return;
        }

        String utr = payout.getUtr();

        if (utr == null || utr.isBlank()) {

            if (payoutId.startsWith("MOCK-PAYOUT-")) {
                throw new RuntimeException(
                        "Mock payout reference is missing.");
            }

            JsonNode payoutDetails =
                    apiClient.get("/payouts/" + payoutId);

            utr = payoutDetails.path("utr").asText();

            payout.setUtr(utr);
            payoutRepository.save(payout);
        }

        if (utr == null || utr.isBlank()) {
            throw new RuntimeException(
                    "Processed payout does not have a UTR yet.");
        }

        LoanApplication loan = payout.getLoanApplication();

        if (loan.getStatus() != LoanStatus.DISBURSEMENT_PENDING) {
            throw new RuntimeException(
                    "Loan is not pending for disbursement.");
        }

        // Create disbursement record.

        LoanDisbursement disbursement = new LoanDisbursement();

        disbursement.setLoanApplication(loan);
        disbursement.setDisbursedAmount(payout.getAmount());
        disbursement.setDisbursementDate(
                payout.getDisbursementDate());
        disbursement.setBankTransactionReference(utr);
        disbursement.setFirstEmiDueDate(
                payout.getFirstEmiDueDate());

        disbursementRepository.save(disbursement);

        // Update loan status.

        loan.setStatus(LoanStatus.DISBURSED);
        loanRepository.save(loan);

        // Generate repayment schedule.

        repaymentScheduleService.generateSchedule(
                loanId,
                payout.getFirstEmiDueDate());

        // Send notifications.

        sendDisbursementEmail(loan, payout, utr);
        sendDisbursementNotification(loan, payout);

        logger.info(
                "Loan {} successfully completed disbursement workflow. "
                + "Payout ID: {}",
                loanId,
                payoutId);
    }

    // =====================================================
    // 4. SEND DISBURSEMENT EMAIL
    // =====================================================

    private void sendDisbursementEmail(
            LoanApplication loan,
            LoanPayout payout,
            String utr) {

        try {

            if (loan.getCustomer() == null
                    || loan.getCustomer().getUser() == null
                    || loan.getCustomer().getUser().getEmail() == null
                    || loan.getCustomer().getUser().getEmail().isBlank()) {

                logger.warn(
                        "Customer email not available for loan {}",
                        loan.getId());

                return;
            }

            String customerEmail =
                    loan.getCustomer().getUser().getEmail();

            boolean mockPayout =
                    payout.getRazorpayPayoutId() != null
                    && payout.getRazorpayPayoutId()
                            .startsWith("MOCK-PAYOUT-");

            String emailRemarks;

            if (mockPayout) {

                emailRemarks = "SIMULATED DISBURSEMENT - "
                        + "No real money was transferred. "
                        + "Mock reference: "
                        + payout.getRazorpayPayoutId();

            } else {

                emailRemarks = utr;
            }

            emailNotificationService.sendDisbursementEmail(
                    customerEmail,
                    loan.getId(),
                    payout.getAmount().toPlainString(),
                    emailRemarks);

            logger.info(
                    "Disbursement email sent for loan {}",
                    loan.getId());

        } catch (Exception e) {

            logger.error(
                    "Failed to send disbursement email for loan {}",
                    loan.getId(),
                    e);
        }
    }

    // =====================================================
    // 5. SEND DISBURSEMENT IN-APP NOTIFICATION
    // =====================================================

    private void sendDisbursementNotification(
            LoanApplication loan,
            LoanPayout payout) {

        try {

            if (loan.getCustomer() == null
                    || loan.getCustomer().getUser() == null) {

                logger.warn(
                        "Customer unavailable for notification. Loan ID: {}",
                        loan.getId());

                return;
            }

            boolean mockPayout =
                    payout.getRazorpayPayoutId() != null
                    && payout.getRazorpayPayoutId()
                            .startsWith("MOCK-PAYOUT-");

            String message;

            if (mockPayout) {

                message = "DEVELOPMENT SIMULATION ONLY: "
                        + "Loan application #"
                        + loan.getId()
                        + " passed the mock disbursement workflow. "
                        + "No real money was transferred.";

            } else {

                message = "Your loan application #"
                        + loan.getId()
                        + " has been successfully disbursed. "
                        + "Amount transferred: ₹"
                        + payout.getAmount().toPlainString()
                        + ". Your repayment schedule is now available.";
            }

            notificationService.sendNotification(
                    loan.getCustomer().getUser(),
                    message);

            logger.info(
                    "Disbursement notification saved for loan {}",
                    loan.getId());

        } catch (Exception e) {

            logger.error(
                    "Failed to create disbursement notification for loan {}",
                    loan.getId(),
                    e);
        }
    }

    // =====================================================
    // 6. MAP RAZORPAY PAYOUT STATUS
    // =====================================================

    private PayoutStatus mapPayoutStatus(String status) {

        if (status == null || status.isBlank()) {
            return PayoutStatus.PENDING;
        }

        return switch (status.toLowerCase()) {

            case "created" -> PayoutStatus.CREATED;

            case "pending" -> PayoutStatus.PENDING;

            case "queued" -> PayoutStatus.PENDING;

            case "processing" -> PayoutStatus.PROCESSING;

            case "processed" -> PayoutStatus.PROCESSED;

            case "reversed" -> PayoutStatus.REVERSED;

            case "cancelled" -> PayoutStatus.CANCELLED;

            case "failed" -> PayoutStatus.FAILED;

            default -> PayoutStatus.PENDING;
        };
    }
}
