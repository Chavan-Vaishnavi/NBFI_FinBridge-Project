package com.example.demo.Service;

import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.DTO.LoanDisbursementRequest;
import com.example.demo.DTO.GuarantorDetailsRequest;
import com.example.demo.Entity.Agent;
import com.example.demo.Entity.LoanApplication;
import com.example.demo.Entity.LoanDisbursement;
import com.example.demo.Entity.LoanDocument;
import com.example.demo.Repository.AgentRepository;
import com.example.demo.Repository.LoanApplicationRepository;
import com.example.demo.Repository.LoanDisbursementRepository;
import com.example.demo.Repository.LoanDocumentRepository;
import com.example.demo.enums.LoanStatus;

@Service
public class LoanService {

    private static final Logger logger =
            LoggerFactory.getLogger(LoanService.class);

    @Autowired
    private LoanApplicationRepository loanRepository;

    @Autowired
    private LoanDisbursementRepository disbursementRepository;

    @Autowired
    private LoanDocumentRepository documentRepository;

    @Autowired
    private AgentRepository agentRepository;

    @Autowired
    private CustomerBankAccountService bankAccountService;

    @Autowired
    private EmailNotificationService emailNotificationService;

    @Autowired
    private NotificationService notificationService;

    // CUSTOMER: APPLY FOR A NEW LOAN

    @Transactional
    public LoanApplication applyForLoan(LoanApplication loan) {

        loan.setAgent(null);
        loan.setStatus(LoanStatus.PENDING_AGENT_VERIFICATION);
        loan.setApplicationDate(LocalDateTime.now());

        LoanApplication savedLoan = loanRepository.save(loan);

        String message =
                "Your loan application #" + savedLoan.getId()
                + " has been submitted successfully. "
                + "It is waiting for agent verification.";

        sendInAppNotification(savedLoan, message);
        sendStatusEmail(savedLoan, "APPLICATION SUBMITTED", message);

        return savedLoan;
    }

    // CUSTOMER: UPDATE ONLY GUARANTOR DETAILS

    @Transactional
    public LoanApplication updateGuarantorDetails(
            Long loanId,
            Long customerId,
            GuarantorDetailsRequest request) {

        LoanApplication loan = getLoanById(loanId);

        if (loan.getCustomer() == null ||
                !loan.getCustomer().getId().equals(customerId)) {

            throw new RuntimeException(
                    "You are not authorized to update this loan."
            );
        }

        LoanStatus status = loan.getStatus();

        if (status != LoanStatus.PENDING_AGENT_VERIFICATION &&
                status != LoanStatus.RETURNED_FOR_CORRECTION &&
                status != LoanStatus.RETURNED_TO_AGENT) {

            throw new RuntimeException(
                    "Guarantor details cannot be updated at this loan stage."
            );
        }

        if (request == null) {
            throw new RuntimeException(
                    "Guarantor details are required."
            );
        }

        // UPDATE GUARANTOR 1

        loan.setGuarantor1Name(request.getGuarantor1Name().trim());

        loan.setGuarantor1Relationship(
                request.getGuarantor1Relationship().trim());

        loan.setGuarantor1Phone(request.getGuarantor1Phone().trim());

        loan.setGuarantor1Email(
                normalizeEmail(request.getGuarantor1Email()));

        loan.setGuarantor1Address(
                request.getGuarantor1Address().trim());

        loan.setGuarantor1Occupation(
                request.getGuarantor1Occupation().trim());

        loan.setGuarantor1MonthlyIncome(
                request.getGuarantor1MonthlyIncome());

        // UPDATE GUARANTOR 2

        loan.setGuarantor2Name(request.getGuarantor2Name().trim());

        loan.setGuarantor2Relationship(
                request.getGuarantor2Relationship().trim());

        loan.setGuarantor2Phone(request.getGuarantor2Phone().trim());

        loan.setGuarantor2Email(
                normalizeEmail(request.getGuarantor2Email()));

        loan.setGuarantor2Address(
                request.getGuarantor2Address().trim());

        loan.setGuarantor2Occupation(
                request.getGuarantor2Occupation().trim());

        loan.setGuarantor2MonthlyIncome(
                request.getGuarantor2MonthlyIncome());

        LoanApplication savedLoan = loanRepository.save(loan);

        logger.info(
                "Guarantor details updated for loan ID {} by customer ID {}",
                loanId, customerId
        );

        String message =
                "The guarantor details for your loan application #"
                + loanId
                + " have been updated successfully.";

        sendInAppNotification(savedLoan, message);

        sendStatusEmail(
                savedLoan,
                "GUARANTOR DETAILS UPDATED",
                message
        );

        return savedLoan;
    }

    private String normalizeEmail(String email) {

        if (email == null || email.isBlank()) {
            return null;
        }

        return email.trim();
    }

    // GET ALL LOANS

    public List<LoanApplication> getAllLoans() {
        return loanRepository.findAll();
    }

    // GET LOAN BY ID

    public LoanApplication getLoanById(Long id) {

        return loanRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Loan not found"));
    }

    // GET CUSTOMER LOANS

    public List<LoanApplication> getCustomerLoans(Long customerId) {
        return loanRepository.findByCustomerId(customerId);
    }

    // GET AGENT LOANS

    public List<LoanApplication> getAgentLoans(Long agentId) {
        return loanRepository.findByAgentId(agentId);
    }

    // ADMIN: ASSIGN AGENT

    @Transactional
    public LoanApplication assignAgent(Long loanId, Long agentId) {

        logger.info(
                "Assigning agent ID {} to loan ID {}",
                agentId, loanId
        );

        LoanApplication loan = getLoanById(loanId);

        Agent agent = agentRepository.findById(agentId)
                .orElseThrow(() ->
                        new RuntimeException("Selected agent not found.")
                );

        if (loan.getStatus() != LoanStatus.PENDING_AGENT_VERIFICATION) {
            throw new RuntimeException(
                    "Agent can only be assigned to a loan "
                    + "awaiting agent verification."
            );
        }

        loan.setAgent(agent);

        LoanApplication savedLoan = loanRepository.save(loan);

        logger.info(
                "Agent ID {} successfully assigned to loan ID {}",
                agentId, loanId
        );

        String message =
                "An agent has been assigned to your loan application #"
                + savedLoan.getId()
                + ". Your application is awaiting agent verification.";

        sendInAppNotification(savedLoan, message);
        sendStatusEmail(savedLoan, "AGENT ASSIGNED", message);

        return savedLoan;
    }

    // GET LOANS BY STATUS

    public List<LoanApplication> getLoansByStatus(LoanStatus status) {
        return loanRepository.findByStatus(status);
    }

    // ADMIN: APPROVE LOAN

    @Transactional
    public LoanApplication approveLoan(Long loanId) {

        LoanApplication loan = getLoanById(loanId);

        if (loan.getStatus() != LoanStatus.VERIFIED_BY_AGENT) {
            throw new RuntimeException("Loan is not verified by agent");
        }

        loan.setStatus(LoanStatus.APPROVED);

        LoanApplication savedLoan = loanRepository.save(loan);

        String message =
                "Good news! Your loan application #"
                + savedLoan.getId()
                + " has been approved by Admin.";

        sendStatusEmail(
                savedLoan,
                "APPROVED",
                "Your loan application has been approved."
        );

        sendInAppNotification(savedLoan, message);

        return savedLoan;
    }

    // ADMIN: REJECT LOAN

    @Transactional
    public LoanApplication rejectLoan(Long loanId) {

        LoanApplication loan = getLoanById(loanId);

        if (loan.getStatus() != LoanStatus.VERIFIED_BY_AGENT) {
            throw new RuntimeException("Loan is not verified by agent");
        }

        loan.setStatus(LoanStatus.REJECTED);

        LoanApplication savedLoan = loanRepository.save(loan);

        String message =
                "Your loan application #" + savedLoan.getId()
                + " has been rejected by Admin.";

        sendStatusEmail(savedLoan, "REJECTED", message);
        sendInAppNotification(savedLoan, message);

        return savedLoan;
    }

    // ADMIN: RETURN LOAN TO AGENT FOR RE-VERIFICATION

    @Transactional
    public LoanApplication returnLoanForCorrection(Long loanId) {

        LoanApplication loan = getLoanById(loanId);

        if (loan.getStatus() != LoanStatus.VERIFIED_BY_AGENT) {
            throw new RuntimeException(
                    "Only applications verified by an agent can be returned."
            );
        }

        /*
         * IMPORTANT:
         * Reset all existing document reviews.
         *
         * This makes the assigned agent review every document again.
         * The uploaded files are not deleted or changed.
         */

        List<LoanDocument> loanDocuments =
                documentRepository.findByLoanApplication_Id(loanId);

        for (LoanDocument document : loanDocuments) {

            document.setVerificationStatus("PENDING");

            document.setAgentRemarks(null);

            document.setVerificationMessage(
                    "Admin returned this application. "
                    + "Agent re-verification is required."
            );
        }

        documentRepository.saveAll(loanDocuments);

        // Keep the existing assigned agent.
        loan.setStatus(LoanStatus.RETURNED_TO_AGENT);

        LoanApplication savedLoan = loanRepository.save(loan);

        logger.info(
                "Loan ID {} returned to assigned agent. "
                + "{} documents reset for re-verification.",
                loanId,
                loanDocuments.size()
        );

        String message =
                "Your loan application #" + savedLoan.getId()
                + " has been returned by Admin to the assigned agent "
                + "for document re-verification.";

        sendStatusEmail(
                savedLoan,
                "RETURNED TO AGENT",
                message
        );

        sendInAppNotification(savedLoan, message);

        return savedLoan;
    }

    // ADMIN: MARK DISBURSEMENT PENDING

    @Transactional
    public LoanApplication markDisbursementPending(Long loanId) {

        LoanApplication loan = getLoanById(loanId);

        if (loan.getStatus() != LoanStatus.APPROVED) {
            throw new RuntimeException("Loan is not approved");
        }

        loan.setStatus(LoanStatus.DISBURSEMENT_PENDING);

        LoanApplication savedLoan = loanRepository.save(loan);

        String message =
                "Your loan application #" + savedLoan.getId()
                + " is approved and awaiting disbursement.";

        sendStatusEmail(
                savedLoan,
                "DISBURSEMENT PENDING",
                "Your loan is approved and is awaiting disbursement."
        );

        sendInAppNotification(savedLoan, message);

        return savedLoan;
    }

    // LEGACY MANUAL LOAN DISBURSEMENT
    // Do not use this method to complete RazorpayX payouts.

    @Transactional
    public LoanApplication markDisbursed(
            Long loanId,
            LoanDisbursementRequest request) {

        LoanApplication loan = getLoanById(loanId);

        if (loan.getStatus() != LoanStatus.DISBURSEMENT_PENDING) {
            throw new RuntimeException(
                    "Loan is not pending disbursement");
        }

        if (disbursementRepository.existsByLoanApplication_Id(loanId)) {
            throw new RuntimeException(
                    "Disbursement has already been recorded");
        }

        if (request == null) {
            throw new RuntimeException(
                    "Disbursement request is required");
        }

        Long customerId = loan.getCustomer().getId();

        if (!bankAccountService.isBankAccountVerified(customerId)) {
            throw new RuntimeException(
                    "Customer bank account has not been verified by Admin");
        }

        if (request.getDisbursedAmount() == null
                || request.getDisbursedAmount().signum() <= 0) {

            throw new RuntimeException("Enter a valid disbursed amount");
        }

        if (request.getDisbursementDate() == null
                || request.getFirstEmiDueDate() == null) {

            throw new RuntimeException(
                    "Disbursement date and first EMI due date are required");
        }

        if (!request.getFirstEmiDueDate()
                .isAfter(request.getDisbursementDate())) {

            throw new RuntimeException(
                    "First EMI due date must be after disbursement date");
        }

        String reference = request.getBankTransactionReference();

        if (reference == null || reference.isBlank()) {
            throw new RuntimeException(
                    "Bank transaction reference is required");
        }

        reference = reference.trim();

        if (disbursementRepository
                .existsByBankTransactionReferenceIgnoreCase(reference)) {

            throw new RuntimeException(
                    "This bank transaction reference is already used");
        }

        LoanDisbursement disbursement = new LoanDisbursement();

        disbursement.setLoanApplication(loan);
        disbursement.setDisbursedAmount(request.getDisbursedAmount());
        disbursement.setDisbursementDate(request.getDisbursementDate());
        disbursement.setBankTransactionReference(reference);
        disbursement.setFirstEmiDueDate(request.getFirstEmiDueDate());

        disbursementRepository.save(disbursement);

        loan.setStatus(LoanStatus.DISBURSED);

        LoanApplication savedLoan = loanRepository.save(loan);

        String message =
                "Your loan application #" + savedLoan.getId()
                + " has been successfully disbursed. Amount: ₹"
                + request.getDisbursedAmount();

        sendInAppNotification(savedLoan, message);

        // Dedicated disbursement email.

        try {

            if (savedLoan.getCustomer() != null
                    && savedLoan.getCustomer().getUser() != null
                    && savedLoan.getCustomer().getUser().getEmail() != null) {

                emailNotificationService.sendDisbursementEmail(
                        savedLoan.getCustomer().getUser().getEmail(),
                        savedLoan.getId(),
                        request.getDisbursedAmount().toString(),
                        reference
                );
            }

        } catch (Exception e) {

            logger.error(
                    "Unable to send disbursement email for loan ID: {}",
                    savedLoan.getId(), e);
        }

        return savedLoan;
    }

    // REUSABLE IN-APP NOTIFICATION

    private void sendInAppNotification(
            LoanApplication loan,
            String message) {

        try {

            if (loan.getCustomer() == null
                    || loan.getCustomer().getUser() == null) {

                logger.warn(
                        "Customer unavailable for notification. Loan ID: {}",
                        loan.getId());

                return;
            }

            notificationService.sendNotification(
                    loan.getCustomer().getUser(),
                    message
            );

        } catch (Exception e) {

            logger.error(
                    "Unable to create in-app notification for loan ID: {}",
                    loan.getId(), e);
        }
    }

    // REUSABLE CUSTOMER EMAIL NOTIFICATION

    private void sendStatusEmail(
            LoanApplication loan,
            String status,
            String remarks) {

        try {

            if (loan.getCustomer() == null
                    || loan.getCustomer().getUser() == null
                    || loan.getCustomer().getUser().getEmail() == null) {

                logger.warn(
                        "Customer email unavailable for loan ID: {}",
                        loan.getId());

                return;
            }

            String customerEmail =
                    loan.getCustomer().getUser().getEmail();

            emailNotificationService.sendLoanStatusEmail(
                    customerEmail,
                    loan.getId(),
                    status,
                    remarks
            );

        } catch (Exception e) {

            logger.error(
                    "Unable to send loan status email for loan ID: {}",
                    loan.getId(), e);
        }
    }
}