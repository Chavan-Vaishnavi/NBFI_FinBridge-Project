
package com.example.demo.Repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.demo.Entity.Payment;
import com.example.demo.enums.PaymentStatus;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    // Get all payments for a particular loan
    List<Payment> findByLoanApplicationId(Long loanApplicationId);

    // Get payments by status (SUCCESS, PENDING, FAILED)
    List<Payment> findByStatus(PaymentStatus status);

    // Check whether a transaction already exists
    boolean existsByTransactionId(String transactionId);
}
