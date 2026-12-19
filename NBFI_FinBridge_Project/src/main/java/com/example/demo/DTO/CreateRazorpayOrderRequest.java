package com.example.demo.DTO;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class CreateRazorpayOrderRequest {

    @NotNull
    @Positive
    private Long repaymentScheduleId;

    public Long getRepaymentScheduleId() {
        return repaymentScheduleId;
    }

    public void setRepaymentScheduleId(Long repaymentScheduleId) {
        this.repaymentScheduleId = repaymentScheduleId;
    }
}