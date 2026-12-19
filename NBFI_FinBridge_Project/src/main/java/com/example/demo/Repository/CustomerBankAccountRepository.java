
package com.example.demo.Repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.demo.Entity.CustomerBankAccount;

public interface CustomerBankAccountRepository
        extends JpaRepository<CustomerBankAccount, Long> {

    Optional<CustomerBankAccount> findByCustomer_Id(Long customerId);

    boolean existsByCustomer_Id(Long customerId);
}
