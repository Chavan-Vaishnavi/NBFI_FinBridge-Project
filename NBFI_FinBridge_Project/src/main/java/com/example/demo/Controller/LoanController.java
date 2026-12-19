
package com.example.demo.Controller;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.example.demo.DTO.LoanApplicationRequest;
import com.example.demo.DTO.GuarantorDetailsRequest;
import com.example.demo.DTO.CustomerBankAccountRequest;
import com.example.demo.Entity.Customer;
import com.example.demo.Entity.LoanApplication;
import com.example.demo.Entity.CustomerBankAccount;
import com.example.demo.Service.CurrentUserService;
import com.example.demo.Service.CustomerBankAccountService;
import com.example.demo.Service.LoanDocumentService;
import com.example.demo.Service.LoanService;
import com.example.demo.Service.LoanApplicationPdfService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/loans")
@CrossOrigin(origins = "http://localhost:5173")
public class LoanController {

    private final CurrentUserService currentUserService;
    private final LoanService loanService;
    private final LoanDocumentService documentService;
    private final CustomerBankAccountService bankAccountService;
    private final LoanApplicationPdfService pdfService;

    public LoanController(
            CurrentUserService currentUserService,
            LoanService loanService,
            LoanDocumentService documentService,
            CustomerBankAccountService bankAccountService,
            LoanApplicationPdfService pdfService) {

        this.currentUserService = currentUserService;
        this.loanService = loanService;
        this.documentService = documentService;
        this.bankAccountService = bankAccountService;
        this.pdfService = pdfService;
    }


    // 1. APPLY FOR NEW LOAN WITH BANK DETAILS AND DOCUMENTS

    @PostMapping(
            value = {"/apply", "/apply-with-documents"},
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    @Transactional
    public ResponseEntity<LoanApplication> applyForLoan(
            @Valid @RequestPart("loan") LoanApplicationRequest request,
            @RequestPart("aadhaar") MultipartFile aadhaar,
            @RequestPart("pan") MultipartFile pan,
            @RequestPart("incomeProof") MultipartFile incomeProof,
            @RequestPart("addressProof") MultipartFile addressProof,
            @RequestPart("bankStatement") MultipartFile bankStatement) {

        Customer customer = currentUserService.getCurrentCustomer();

        LoanApplication loan = new LoanApplication();

        loan.setCustomer(customer);
        loan.setDateOfBirth(request.getDateOfBirth());
        loan.setApplicationAddress(request.getApplicationAddress());
        loan.setApplicationCity(request.getApplicationCity());
        loan.setApplicationState(request.getApplicationState());
        loan.setPinCode(request.getPinCode());

        loan.setEmploymentType(request.getEmploymentType());
        loan.setEmployerName(request.getEmployerName());
        loan.setMonthlyIncome(request.getMonthlyIncome());
        loan.setWorkExperienceYears(request.getWorkExperienceYears());
        loan.setExistingMonthlyEmi(request.getExistingMonthlyEmi());

        loan.setLoanCategory(request.getLoanCategory());
        loan.setLoanAmount(request.getLoanAmount());
        loan.setLoanTenure(request.getLoanTenure());
        loan.setLoanPurpose(request.getLoanPurpose());
        loan.setRepaymentMethod(request.getRepaymentMethod());

        // Guarantor 1
        loan.setGuarantor1Name(request.getGuarantor1Name());
        loan.setGuarantor1Relationship(request.getGuarantor1Relationship());
        loan.setGuarantor1Phone(request.getGuarantor1Phone());
        loan.setGuarantor1Email(request.getGuarantor1Email());
        loan.setGuarantor1Address(request.getGuarantor1Address());
        loan.setGuarantor1Occupation(request.getGuarantor1Occupation());
        loan.setGuarantor1MonthlyIncome(
                request.getGuarantor1MonthlyIncome());

        // Guarantor 2
        loan.setGuarantor2Name(request.getGuarantor2Name());
        loan.setGuarantor2Relationship(request.getGuarantor2Relationship());
        loan.setGuarantor2Phone(request.getGuarantor2Phone());
        loan.setGuarantor2Email(request.getGuarantor2Email());
        loan.setGuarantor2Address(request.getGuarantor2Address());
        loan.setGuarantor2Occupation(request.getGuarantor2Occupation());
        loan.setGuarantor2MonthlyIncome(
                request.getGuarantor2MonthlyIncome());

        // Agent is assigned later by admin.
        loan.setAgent(null);
        loan.setAnnualInterestRate(new BigDecimal("3.00"));

        LoanApplication savedLoan = loanService.applyForLoan(loan);

        bankAccountService.saveBankAccount(
                customer,
                request.getAccountHolderName(),
                request.getBankName(),
                request.getAccountNumber(),
                request.getIfscCode(),
                request.getAccountType()
        );

        documentService.uploadRequiredDocuments(
                savedLoan.getId(),
                aadhaar,
                pan,
                incomeProof,
                addressProof,
                bankStatement
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(savedLoan);
    }


    // 2. GET ONE LOAN APPLICATION

    @GetMapping("/{loanId}")
    public ResponseEntity<LoanApplication> getMyLoan(
            @PathVariable Long loanId) {

        Customer customer = currentUserService.getCurrentCustomer();
        LoanApplication loan = loanService.getLoanById(loanId);

        if (!loan.getCustomer().getId().equals(customer.getId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        return ResponseEntity.ok(loan);
    }


    // 3. GET ALL LOANS OF CURRENT CUSTOMER

    @GetMapping("/my-loans")
    public ResponseEntity<List<LoanApplication>> getMyLoans() {

        Customer customer = currentUserService.getCurrentCustomer();

        return ResponseEntity.ok(
                loanService.getCustomerLoans(customer.getId())
        );
    }


    // 4. CUSTOMER: UPDATE GUARANTOR DETAILS OF EXISTING LOAN

    @PutMapping("/{loanId}/guarantors")
    public ResponseEntity<?> updateGuarantorDetails(
            @PathVariable Long loanId,
            @Valid @RequestBody GuarantorDetailsRequest request) {

        Customer customer = currentUserService.getCurrentCustomer();

        LoanApplication updatedLoan =
                loanService.updateGuarantorDetails(
                        loanId,
                        customer.getId(),
                        request
                );

        return ResponseEntity.ok(
                Map.of(
                        "message",
                        "Guarantor details updated successfully.",
                        "loanId",
                        updatedLoan.getId(),
                        "guarantor1Name",
                        updatedLoan.getGuarantor1Name(),
                        "guarantor2Name",
                        updatedLoan.getGuarantor2Name()
                )
        );
    }


    // 5. DOWNLOAD LOAN APPLICATION PDF

    @GetMapping("/{loanId}/application-pdf")
    public ResponseEntity<byte[]> downloadLoanApplicationPdf(
            @PathVariable Long loanId) {

        Customer customer = currentUserService.getCurrentCustomer();
        LoanApplication loan = loanService.getLoanById(loanId);

        // Customers can download only their own application.
        if (!loan.getCustomer().getId().equals(customer.getId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        CustomerBankAccount bankAccount = null;

        try {
            bankAccount =
                    bankAccountService.getBankAccount(customer.getId());
        } catch (RuntimeException ignored) {
            // PDF can still be generated if bank account is unavailable.
        }

        byte[] pdf =
                pdfService.generateApplicationPdf(loan, bankAccount);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=FinBridge_Loan_Application_"
                                + loanId + ".pdf"
                )
                .body(pdf);
    }


    // 6. GET CUSTOMER BANK ACCOUNT DETAILS

    @GetMapping("/my-bank-account")
    public ResponseEntity<?> getMyBankAccount() {

        Customer customer = currentUserService.getCurrentCustomer();

        try {
            CustomerBankAccount account =
                    bankAccountService.getBankAccount(customer.getId());

            return ResponseEntity.ok(
                    getMaskedBankAccountResponse(account));

        } catch (RuntimeException ex) {

            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of(
                            "message",
                            "Bank account details not found."
                    ));
        }
    }


    // 7. ADD OR UPDATE BANK DETAILS FOR EXISTING CUSTOMER

    @PutMapping("/my-bank-account")
    public ResponseEntity<?> saveMyBankAccount(
            @Valid @RequestBody CustomerBankAccountRequest request) {

        Customer customer = currentUserService.getCurrentCustomer();

        CustomerBankAccount account =
                bankAccountService.saveBankAccount(
                        customer,
                        request.getAccountHolderName(),
                        request.getBankName(),
                        request.getAccountNumber(),
                        request.getIfscCode(),
                        request.getAccountType()
                );

        return ResponseEntity.ok(
                getMaskedBankAccountResponse(account));
    }


    // 8. MASK ACCOUNT NUMBER BEFORE RETURNING RESPONSE

    private Map<String, Object> getMaskedBankAccountResponse(
            CustomerBankAccount account) {

        String accountNumber = account.getAccountNumber();

        String maskedNumber =
                "X".repeat(Math.max(0, accountNumber.length() - 4))
                + accountNumber.substring(
                        Math.max(0, accountNumber.length() - 4)
                );

        return Map.of(
                "accountHolderName", account.getAccountHolderName(),
                "bankName", account.getBankName(),
                "maskedAccountNumber", maskedNumber,
                "ifscCode", account.getIfscCode(),
                "accountType", account.getAccountType(),
                "verificationStatus", account.getVerificationStatus()
        );
    }
}
