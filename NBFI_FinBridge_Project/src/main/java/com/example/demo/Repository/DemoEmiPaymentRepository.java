
package com.example.demo.Repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.demo.Entity.DemoEmiPayment;

@Repository
public interface DemoEmiPaymentRepository
        extends JpaRepository<DemoEmiPayment, Long> {

    Optional<DemoEmiPayment> findByTransactionReference(
            String transactionReference);
}
