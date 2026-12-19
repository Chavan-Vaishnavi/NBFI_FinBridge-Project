
package com.example.demo.DTO;

import java.time.LocalDate;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;

public class InitiatePayoutRequest {

    @NotNull(message = "Disbursement date is required.")
    @FutureOrPresent(message = "Disbursement date cannot be in the past.")
    private LocalDate disbursementDate;

    @NotNull(message = "First EMI due date is required.")
    @FutureOrPresent(message = "First EMI due date cannot be in the past.")
    private LocalDate firstEmiDueDate;

    public LocalDate getDisbursementDate() {
        return disbursementDate;
    }

    public void setDisbursementDate(LocalDate disbursementDate) {
        this.disbursementDate = disbursementDate;
    }

    public LocalDate getFirstEmiDueDate() {
        return firstEmiDueDate;
    }

    public void setFirstEmiDueDate(LocalDate firstEmiDueDate) {
        this.firstEmiDueDate = firstEmiDueDate;
    }
}
