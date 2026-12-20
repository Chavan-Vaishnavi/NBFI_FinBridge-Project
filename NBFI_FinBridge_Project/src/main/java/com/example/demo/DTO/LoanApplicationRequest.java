
package com.example.demo.DTO;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.*;

public class LoanApplicationRequest {

    @NotNull
    private LocalDate dateOfBirth;

    @NotBlank
    private String applicationAddress;

    @NotBlank
    private String applicationCity;

    @NotBlank
    private String applicationState;

    @NotBlank
    @Pattern(regexp = "^[0-9]{6}$",
             message = "PIN code must contain 6 digits")
    private String pinCode;

    @NotBlank
    private String employmentType;

    private String employerName;

    @NotNull
    @DecimalMin("0.0")
    private BigDecimal monthlyIncome;

    @NotNull
    @Min(0)
    private Integer workExperienceYears;

    @NotNull
    @DecimalMin("0.0")
    private BigDecimal existingMonthlyEmi;

    @NotBlank
    private String loanCategory;

    @NotNull
    @DecimalMin("1.0")
    private BigDecimal loanAmount;

    @NotNull
    @Min(1)
    @Max(360)
    private Integer loanTenure;

    @NotBlank
    private String loanPurpose;

    @NotBlank
    private String repaymentMethod;

    // Bank account details
    @NotBlank
    private String accountHolderName;

    @NotBlank
    private String bankName;

    @NotBlank
    @Pattern(regexp = "^[0-9]{9,18}$",
             message = "Enter a valid account number")
    private String accountNumber;

    @NotBlank
    @Pattern(regexp = "^[A-Za-z]{4}0[A-Za-z0-9]{6}$",
             message = "Enter a valid IFSC code")
    private String ifscCode;

    @NotBlank
    @Pattern(regexp = "^(SAVINGS|CURRENT)$")
    private String accountType;

    // Guarantor 1
    @NotBlank
    private String guarantor1Name;

    @NotBlank
    private String guarantor1Relationship;

    @NotBlank
    @Pattern(regexp = "^[0-9]{10}$",
             message = "Guarantor 1 phone must contain 10 digits")
    private String guarantor1Phone;

    @Email
    private String guarantor1Email;

    @NotBlank
    private String guarantor1Address;

    @NotBlank
    private String guarantor1Occupation;

    @NotNull
    @DecimalMin("0.0")
    private BigDecimal guarantor1MonthlyIncome;

    // Guarantor 2
    @NotBlank
    private String guarantor2Name;

    @NotBlank
    private String guarantor2Relationship;

    @NotBlank
    @Pattern(regexp = "^[0-9]{10}$",
             message = "Guarantor 2 phone must contain 10 digits")
    private String guarantor2Phone;

    @Email
    private String guarantor2Email;

    @NotBlank
    private String guarantor2Address;

    @NotBlank
    private String guarantor2Occupation;

    @NotNull
    @DecimalMin("0.0")
    private BigDecimal guarantor2MonthlyIncome;

    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public void setDateOfBirth(LocalDate value) { this.dateOfBirth = value; }

    public String getApplicationAddress() { return applicationAddress; }
    public void setApplicationAddress(String value) { this.applicationAddress = value; }

    public String getApplicationCity() { return applicationCity; }
    public void setApplicationCity(String value) { this.applicationCity = value; }

    public String getApplicationState() { return applicationState; }
    public void setApplicationState(String value) { this.applicationState = value; }

    public String getPinCode() { return pinCode; }
    public void setPinCode(String value) { this.pinCode = value; }

    public String getEmploymentType() { return employmentType; }
    public void setEmploymentType(String value) { this.employmentType = value; }

    public String getEmployerName() { return employerName; }
    public void setEmployerName(String value) { this.employerName = value; }

    public BigDecimal getMonthlyIncome() { return monthlyIncome; }
    public void setMonthlyIncome(BigDecimal value) { this.monthlyIncome = value; }

    public Integer getWorkExperienceYears() { return workExperienceYears; }
    public void setWorkExperienceYears(Integer value) { this.workExperienceYears = value; }

    public BigDecimal getExistingMonthlyEmi() { return existingMonthlyEmi; }
    public void setExistingMonthlyEmi(BigDecimal value) { this.existingMonthlyEmi = value; }

    public String getLoanCategory() { return loanCategory; }
    public void setLoanCategory(String value) { this.loanCategory = value; }

    public BigDecimal getLoanAmount() { return loanAmount; }
    public void setLoanAmount(BigDecimal value) { this.loanAmount = value; }

    public Integer getLoanTenure() { return loanTenure; }
    public void setLoanTenure(Integer value) { this.loanTenure = value; }

    public String getLoanPurpose() { return loanPurpose; }
    public void setLoanPurpose(String value) { this.loanPurpose = value; }

    public String getRepaymentMethod() { return repaymentMethod; }
    public void setRepaymentMethod(String value) { this.repaymentMethod = value; }

    public String getAccountHolderName() { return accountHolderName; }
    public void setAccountHolderName(String value) { this.accountHolderName = value; }

    public String getBankName() { return bankName; }
    public void setBankName(String value) { this.bankName = value; }

    public String getAccountNumber() { return accountNumber; }
    public void setAccountNumber(String value) { this.accountNumber = value; }

    public String getIfscCode() { return ifscCode; }
    public void setIfscCode(String value) {
        this.ifscCode = value == null ? null : value.trim().toUpperCase();
    }

    public String getAccountType() { return accountType; }
    public void setAccountType(String value) {
        this.accountType = value == null ? null : value.trim().toUpperCase();
    }

    public String getGuarantor1Name() { return guarantor1Name; }
    public void setGuarantor1Name(String value) { this.guarantor1Name = value; }

    public String getGuarantor1Relationship() { return guarantor1Relationship; }
    public void setGuarantor1Relationship(String value) { this.guarantor1Relationship = value; }

    public String getGuarantor1Phone() { return guarantor1Phone; }
    public void setGuarantor1Phone(String value) { this.guarantor1Phone = value; }

    public String getGuarantor1Email() { return guarantor1Email; }
    public void setGuarantor1Email(String value) { this.guarantor1Email = value; }

    public String getGuarantor1Address() { return guarantor1Address; }
    public void setGuarantor1Address(String value) { this.guarantor1Address = value; }

    public String getGuarantor1Occupation() { return guarantor1Occupation; }
    public void setGuarantor1Occupation(String value) { this.guarantor1Occupation = value; }

    public BigDecimal getGuarantor1MonthlyIncome() { return guarantor1MonthlyIncome; }
    public void setGuarantor1MonthlyIncome(BigDecimal value) { this.guarantor1MonthlyIncome = value; }

    public String getGuarantor2Name() { return guarantor2Name; }
    public void setGuarantor2Name(String value) { this.guarantor2Name = value; }

    public String getGuarantor2Relationship() { return guarantor2Relationship; }
    public void setGuarantor2Relationship(String value) { this.guarantor2Relationship = value; }

    public String getGuarantor2Phone() { return guarantor2Phone; }
    public void setGuarantor2Phone(String value) { this.guarantor2Phone = value; }

    public String getGuarantor2Email() { return guarantor2Email; }
    public void setGuarantor2Email(String value) { this.guarantor2Email = value; }

    public String getGuarantor2Address() { return guarantor2Address; }
    public void setGuarantor2Address(String value) { this.guarantor2Address = value; }

    public String getGuarantor2Occupation() { return guarantor2Occupation; }
    public void setGuarantor2Occupation(String value) { this.guarantor2Occupation = value; }

    public BigDecimal getGuarantor2MonthlyIncome() { return guarantor2MonthlyIncome; }
    public void setGuarantor2MonthlyIncome(BigDecimal value) { this.guarantor2MonthlyIncome = value; }
}
