package com.example.demo.DTO;

import com.example.demo.Entity.CustomerBankAccount;

public class CustomerBankAccountResponse {

    private Long id;
    private String accountHolderName;
    private String bankName;
    private String maskedAccountNumber;
    private String ifscCode;
    private String accountType;
    private String verificationStatus;

    public CustomerBankAccountResponse(CustomerBankAccount account) {

        this.id = account.getId();
        this.accountHolderName = account.getAccountHolderName();
        this.bankName = account.getBankName();

        String number = account.getAccountNumber();

        if (number != null && number.length() >= 4) {
            this.maskedAccountNumber =
                    "XXXX" + number.substring(number.length() - 4);
        } else {
            this.maskedAccountNumber = "XXXX";
        }

        this.ifscCode = account.getIfscCode();
        this.accountType = account.getAccountType();
        this.verificationStatus = account.getVerificationStatus();
    }

    public Long getId() {
        return id;
    }

    public String getAccountHolderName() {
        return accountHolderName;
    }

    public String getBankName() {
        return bankName;
    }

    public String getMaskedAccountNumber() {
        return maskedAccountNumber;
    }

    public String getIfscCode() {
        return ifscCode;
    }

    public String getAccountType() {
        return accountType;
    }

    public String getVerificationStatus() {
        return verificationStatus;
    }
}
