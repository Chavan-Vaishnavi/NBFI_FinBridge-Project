package com.example.demo.Entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.example.demo.enums.PayoutStatus;

import jakarta.persistence.*;

@Entity
@Table(
    name = "loan_payouts",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_loan_payout_idempotency",
            columnNames = "idempotency_key"
        )
    }
)
public class LoanPayout {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "loan_application_id", nullable = false)
    private LoanApplication loanApplication;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(unique = true)
    private String razorpayPayoutId;

    @Column(nullable = false, unique = true)
    private String idempotencyKey;

    private String referenceId;

    private String utr;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PayoutStatus status = PayoutStatus.CREATED;

    @Column(length = 1000)
    private String failureReason;
    

	@Column(name = "disbursement_date")
	private java.time.LocalDate disbursementDate;
	
	@Column(name = "first_emi_due_date")
	private java.time.LocalDate firstEmiDueDate;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @PrePersist
    public void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    public void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public LoanApplication getLoanApplication() {
        return loanApplication;
    }

    public void setLoanApplication(LoanApplication loanApplication) {
        this.loanApplication = loanApplication;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getRazorpayPayoutId() {
        return razorpayPayoutId;
    }

    public void setRazorpayPayoutId(String razorpayPayoutId) {
        this.razorpayPayoutId = razorpayPayoutId;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public void setIdempotencyKey(String idempotencyKey) {
        this.idempotencyKey = idempotencyKey;
    }

    public String getReferenceId() {
        return referenceId;
    }

    public void setReferenceId(String referenceId) {
        this.referenceId = referenceId;
    }

    public String getUtr() {
        return utr;
    }

    public void setUtr(String utr) {
        this.utr = utr;
    }

    public PayoutStatus getStatus() {
        return status;
    }

    public void setStatus(PayoutStatus status) {
        this.status = status;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public void setFailureReason(String failureReason) {
        this.failureReason = failureReason;
    }
    

	public java.time.LocalDate getDisbursementDate() {
	    return disbursementDate;
	}
	
	public void setDisbursementDate(
	        java.time.LocalDate disbursementDate) {
	    this.disbursementDate = disbursementDate;
	}
	
	public java.time.LocalDate getFirstEmiDueDate() {
	    return firstEmiDueDate;
	}
	
	public void setFirstEmiDueDate(
	        java.time.LocalDate firstEmiDueDate) {
	    this.firstEmiDueDate = firstEmiDueDate;
	}

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}