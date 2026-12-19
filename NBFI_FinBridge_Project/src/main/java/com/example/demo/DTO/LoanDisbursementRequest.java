
package com.example.demo.DTO;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class LoanDisbursementRequest {

    @NotNull(message = "Disbursed amount is required")
    @DecimalMin(value = "0.01",
            message = "Disbursed amount must be greater than zero")
    private BigDecimal disbursedAmount;

    @NotNull(message = "Disbursement date is required")
    private LocalDate disbursementDate;

    @NotBlank(message = "Bank transaction reference is required")
    @Size(max = 100,
            message = "Transaction reference cannot exceed 100 characters")
    private String bankTransactionReference;

    @NotNull(message = "First EMI due date is required")
    private LocalDate firstEmiDueDate;

    public BigDecimal getDisbursedAmount() {
        return disbursedAmount;
    }

    public void setDisbursedAmount(BigDecimal disbursedAmount) {
        this.disbursedAmount = disbursedAmount;
    }

    public LocalDate getDisbursementDate() {
        return disbursementDate;
    }

    public void setDisbursementDate(LocalDate disbursementDate) {
        this.disbursementDate = disbursementDate;
    }

    public String getBankTransactionReference() {
        return bankTransactionReference;
    }

    public void setBankTransactionReference(String bankTransactionReference) {
        this.bankTransactionReference = bankTransactionReference;
    }

    public LocalDate getFirstEmiDueDate() {
        return firstEmiDueDate;
    }

    public void setFirstEmiDueDate(LocalDate firstEmiDueDate) {
        this.firstEmiDueDate = firstEmiDueDate;
    }
}
