
package com.example.demo.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class CustomerBankAccountRequest {

    @NotBlank(message = "Account holder name is required.")
    @Size(max = 100)
    private String accountHolderName;

    @NotBlank(message = "Bank name is required.")
    @Size(max = 100)
    private String bankName;

    @NotBlank(message = "Account number is required.")
    @Pattern(
        regexp = "^[0-9]{9,18}$",
        message = "Account number must contain 9 to 18 digits."
    )
    private String accountNumber;

    @NotBlank(message = "IFSC code is required.")
    @Pattern(
        regexp = "^[A-Za-z]{4}0[A-Za-z0-9]{6}$",
        message = "Enter a valid 11-character IFSC code."
    )
    private String ifscCode;

    @NotBlank(message = "Account type is required.")
    @Pattern(
        regexp = "(?i)SAVINGS|CURRENT",
        message = "Account type must be SAVINGS or CURRENT."
    )
    private String accountType;

    public String getAccountHolderName() {
        return accountHolderName;
    }

    public void setAccountHolderName(String accountHolderName) {
        this.accountHolderName = accountHolderName;
    }

    public String getBankName() {
        return bankName;
    }

    public void setBankName(String bankName) {
        this.bankName = bankName;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public void setAccountNumber(String accountNumber) {
        this.accountNumber = accountNumber;
    }

    public String getIfscCode() {
        return ifscCode;
    }

    public void setIfscCode(String ifscCode) {
        this.ifscCode = ifscCode;
    }

    public String getAccountType() {
        return accountType;
    }

    public void setAccountType(String accountType) {
        this.accountType = accountType;
    }
}
