
package com.example.demo.DTO;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public class GuarantorDetailsRequest {

    // =====================================
    // GUARANTOR 1 DETAILS
    // =====================================

    @NotBlank(message = "Guarantor 1 name is required")
    private String guarantor1Name;

    @NotBlank(message = "Guarantor 1 relationship is required")
    private String guarantor1Relationship;

    @NotBlank(message = "Guarantor 1 phone is required")
    @Pattern(
        regexp = "^[0-9]{10}$",
        message = "Guarantor 1 phone must contain exactly 10 digits"
    )
    private String guarantor1Phone;

    @Email(message = "Enter a valid guarantor 1 email")
    private String guarantor1Email;

    @NotBlank(message = "Guarantor 1 address is required")
    private String guarantor1Address;

    @NotBlank(message = "Guarantor 1 occupation is required")
    private String guarantor1Occupation;

    @NotNull(message = "Guarantor 1 monthly income is required")
    @DecimalMin(
        value = "0.0",
        message = "Guarantor 1 income cannot be negative"
    )
    private BigDecimal guarantor1MonthlyIncome;


    // =====================================
    // GUARANTOR 2 DETAILS
    // =====================================

    @NotBlank(message = "Guarantor 2 name is required")
    private String guarantor2Name;

    @NotBlank(message = "Guarantor 2 relationship is required")
    private String guarantor2Relationship;

    @NotBlank(message = "Guarantor 2 phone is required")
    @Pattern(
        regexp = "^[0-9]{10}$",
        message = "Guarantor 2 phone must contain exactly 10 digits"
    )
    private String guarantor2Phone;

    @Email(message = "Enter a valid guarantor 2 email")
    private String guarantor2Email;

    @NotBlank(message = "Guarantor 2 address is required")
    private String guarantor2Address;

    @NotBlank(message = "Guarantor 2 occupation is required")
    private String guarantor2Occupation;

    @NotNull(message = "Guarantor 2 monthly income is required")
    @DecimalMin(
        value = "0.0",
        message = "Guarantor 2 income cannot be negative"
    )
    private BigDecimal guarantor2MonthlyIncome;


    // =====================================
    // GUARANTOR 1 GETTERS AND SETTERS
    // =====================================

    public String getGuarantor1Name() {
        return guarantor1Name;
    }

    public void setGuarantor1Name(String guarantor1Name) {
        this.guarantor1Name = guarantor1Name;
    }

    public String getGuarantor1Relationship() {
        return guarantor1Relationship;
    }

    public void setGuarantor1Relationship(String guarantor1Relationship) {
        this.guarantor1Relationship = guarantor1Relationship;
    }

    public String getGuarantor1Phone() {
        return guarantor1Phone;
    }

    public void setGuarantor1Phone(String guarantor1Phone) {
        this.guarantor1Phone = guarantor1Phone;
    }

    public String getGuarantor1Email() {
        return guarantor1Email;
    }

    public void setGuarantor1Email(String guarantor1Email) {
        this.guarantor1Email = guarantor1Email;
    }

    public String getGuarantor1Address() {
        return guarantor1Address;
    }

    public void setGuarantor1Address(String guarantor1Address) {
        this.guarantor1Address = guarantor1Address;
    }

    public String getGuarantor1Occupation() {
        return guarantor1Occupation;
    }

    public void setGuarantor1Occupation(String guarantor1Occupation) {
        this.guarantor1Occupation = guarantor1Occupation;
    }

    public BigDecimal getGuarantor1MonthlyIncome() {
        return guarantor1MonthlyIncome;
    }

    public void setGuarantor1MonthlyIncome(
            BigDecimal guarantor1MonthlyIncome) {
        this.guarantor1MonthlyIncome = guarantor1MonthlyIncome;
    }


    // =====================================
    // GUARANTOR 2 GETTERS AND SETTERS
    // =====================================

    public String getGuarantor2Name() {
        return guarantor2Name;
    }

    public void setGuarantor2Name(String guarantor2Name) {
        this.guarantor2Name = guarantor2Name;
    }

    public String getGuarantor2Relationship() {
        return guarantor2Relationship;
    }

    public void setGuarantor2Relationship(String guarantor2Relationship) {
        this.guarantor2Relationship = guarantor2Relationship;
    }

    public String getGuarantor2Phone() {
        return guarantor2Phone;
    }

    public void setGuarantor2Phone(String guarantor2Phone) {
        this.guarantor2Phone = guarantor2Phone;
    }

    public String getGuarantor2Email() {
        return guarantor2Email;
    }

    public void setGuarantor2Email(String guarantor2Email) {
        this.guarantor2Email = guarantor2Email;
    }

    public String getGuarantor2Address() {
        return guarantor2Address;
    }

    public void setGuarantor2Address(String guarantor2Address) {
        this.guarantor2Address = guarantor2Address;
    }

    public String getGuarantor2Occupation() {
        return guarantor2Occupation;
    }

    public void setGuarantor2Occupation(String guarantor2Occupation) {
        this.guarantor2Occupation = guarantor2Occupation;
    }

    public BigDecimal getGuarantor2MonthlyIncome() {
        return guarantor2MonthlyIncome;
    }

    public void setGuarantor2MonthlyIncome(
            BigDecimal guarantor2MonthlyIncome) {
        this.guarantor2MonthlyIncome = guarantor2MonthlyIncome;
    }
}
