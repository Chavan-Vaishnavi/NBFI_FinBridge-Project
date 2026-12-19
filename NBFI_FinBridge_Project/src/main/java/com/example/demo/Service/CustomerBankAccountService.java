
package com.example.demo.Service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.Entity.Customer;
import com.example.demo.Entity.CustomerBankAccount;
import com.example.demo.Repository.CustomerBankAccountRepository;

@Service
public class CustomerBankAccountService {

    private final CustomerBankAccountRepository repository;

    @Value("${finbridge.bank-verification.mock-enabled:false}")
    private boolean mockVerificationEnabled;

    public CustomerBankAccountService(
            CustomerBankAccountRepository repository) {

        this.repository = repository;
    }

    // Save or update customer bank account
    @Transactional
    public CustomerBankAccount saveBankAccount(
            Customer customer,
            String holderName,
            String bankName,
            String accountNumber,
            String ifsc,
            String accountType) {

        CustomerBankAccount account = repository
                .findByCustomer_Id(customer.getId())
                .orElseGet(CustomerBankAccount::new);

        account.setCustomer(customer);
        account.setAccountHolderName(holderName.trim());
        account.setBankName(bankName.trim());
        account.setAccountNumber(accountNumber.trim());
        account.setIfscCode(ifsc.trim().toUpperCase());
        account.setAccountType(accountType.trim().toUpperCase());

        // New or changed bank details require fresh verification.
        account.setVerificationStatus("PENDING");

        // Clear old provider IDs after bank detail changes.
        account.setRazorpayContactId(null);
        account.setRazorpayFundAccountId(null);

        return repository.save(account);
    }

    // Get customer bank account
    public CustomerBankAccount getBankAccount(Long customerId) {

        return repository.findByCustomer_Id(customerId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Bank account details not found."
                        )
                );
    }

    // Development-only simulated bank verification
    @Transactional
    public CustomerBankAccount simulateTestVerification(
            Long customerId) {

        if (!mockVerificationEnabled) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Test bank verification is disabled."
            );
        }

        CustomerBankAccount account = getBankAccount(customerId);

        if (!"PENDING".equalsIgnoreCase(
                account.getVerificationStatus())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only pending bank accounts can be test verified."
            );
        }

        // This is a simulation, not actual bank verification.
        account.setVerificationStatus("TEST_VERIFIED");

        return repository.save(account);
    }

    // Check actual bank verification
    public boolean isBankAccountVerified(Long customerId) {

        return repository.findByCustomer_Id(customerId)
                .map(account ->
                        "VERIFIED".equalsIgnoreCase(
                                account.getVerificationStatus()
                        )
                )
                .orElse(false);
    }
}
