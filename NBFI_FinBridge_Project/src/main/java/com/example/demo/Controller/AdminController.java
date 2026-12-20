
package com.example.demo.Controller;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import com.example.demo.DTO.InitiatePayoutRequest;
import com.example.demo.Entity.AgentInvitation;
import com.example.demo.Entity.CustomerBankAccount;
import com.example.demo.Service.AgentInvitationService;
import com.example.demo.Service.CustomerBankAccountService;
import com.example.demo.Service.LoanService;
import com.example.demo.Service.RazorpayPayoutService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin")
@CrossOrigin(origins = "http://localhost:5173")
@PreAuthorize("hasRole('ADMIN')")
@Validated
public class AdminController {

    private static final Logger logger =
            LoggerFactory.getLogger(AdminController.class);

    private final LoanService loanService;
    private final RazorpayPayoutService razorpayPayoutService;
    private final CustomerBankAccountService customerBankAccountService;
    private final AgentInvitationService agentInvitationService;

    public AdminController(
            LoanService loanService,
            RazorpayPayoutService razorpayPayoutService,
            CustomerBankAccountService customerBankAccountService,
            AgentInvitationService agentInvitationService) {

        this.loanService = loanService;
        this.razorpayPayoutService = razorpayPayoutService;
        this.customerBankAccountService = customerBankAccountService;
        this.agentInvitationService = agentInvitationService;
    }

    // Generate agent invitation code
    @PostMapping("/agent-invitations")
    public ResponseEntity<?> generateAgentInvitation() {

        logger.info("Admin requested a new agent invitation code.");

        AgentInvitation invitation =
                agentInvitationService.generateInvitation();

        logger.info("Agent invitation code generated successfully.");

        return ResponseEntity.ok(invitation);
    }

    // Get all loans
    @GetMapping("/loans")
    public ResponseEntity<?> getAllLoans() {

        logger.info("Admin requested all loans.");

        return ResponseEntity.ok(loanService.getAllLoans());
    }

    // Assign agent to loan
    @PutMapping("/loans/{loanId}/assign-agent/{agentId}")
    public ResponseEntity<?> assignAgent(
            @PathVariable Long loanId,
            @PathVariable Long agentId) {

        logger.info(
                "Admin assigning agent ID {} to loan ID {}",
                agentId,
                loanId
        );

        return ResponseEntity.ok(
                loanService.assignAgent(loanId, agentId)
        );
    }

    // Approve loan
    @PutMapping("/loans/{loanId}/approve")
    public ResponseEntity<?> approveLoan(
            @PathVariable Long loanId) {

        logger.info("Admin approving loan ID: {}", loanId);

        return ResponseEntity.ok(
                loanService.approveLoan(loanId)
        );
    }

    // Reject loan
    @PutMapping("/loans/{loanId}/reject")
    public ResponseEntity<?> rejectLoan(
            @PathVariable Long loanId) {

        logger.info("Admin rejecting loan ID: {}", loanId);

        return ResponseEntity.ok(
                loanService.rejectLoan(loanId)
        );
    }

    // Return loan for correction
    @PutMapping("/loans/{loanId}/return")
    public ResponseEntity<?> returnLoanForCorrection(
            @PathVariable Long loanId) {

        logger.info("Admin returning loan ID: {}", loanId);

        return ResponseEntity.ok(
                loanService.returnLoanForCorrection(loanId)
        );
    }

    // Mark loan as pending disbursement
    @PutMapping("/loans/{loanId}/disbursement-pending")
    public ResponseEntity<?> markDisbursementPending(
            @PathVariable Long loanId) {

        logger.info(
                "Admin marking loan ID {} as disbursement pending.",
                loanId
        );

        return ResponseEntity.ok(
                loanService.markDisbursementPending(loanId)
        );
    }

    // Initiate loan payout
    @PutMapping("/loans/{loanId}/disburse")
    public ResponseEntity<?> initiateLoanDisbursement(
            @PathVariable Long loanId,
            @Valid @RequestBody InitiatePayoutRequest request) {

        logger.info(
                "ADMIN DISBURSEMENT CONTROLLER REACHED. Loan ID: {}",
                loanId
        );

        logger.info(
                "Disbursement date: {}, First EMI due date: {}",
                request.getDisbursementDate(),
                request.getFirstEmiDueDate()
        );

        String result = razorpayPayoutService.initiateLoanPayout(
                loanId,
                request.getDisbursementDate(),
                request.getFirstEmiDueDate()
        );

        logger.info(
                "PAYOUT SERVICE COMPLETED. Loan ID: {}",
                loanId
        );

        return ResponseEntity.ok(result);
    }

    // Development-only: simulate bank account verification
    @PutMapping("/bank-accounts/{customerId}/test-verify")
    public ResponseEntity<?> testVerifyBankAccount(
            @PathVariable Long customerId) {

        logger.info(
                "Admin requested TEST bank verification for customer ID: {}",
                customerId
        );

        CustomerBankAccount account =
                customerBankAccountService.simulateTestVerification(
                        customerId
                );

        return ResponseEntity.ok(
                Map.of(
                        "message", "Bank account test verification successful.",
                        "customerId", customerId,
                        "bankAccountId", account.getId(),
                        "bankName", account.getBankName(),
                        "verificationStatus",
                        account.getVerificationStatus()
                )
        );
    }
}
