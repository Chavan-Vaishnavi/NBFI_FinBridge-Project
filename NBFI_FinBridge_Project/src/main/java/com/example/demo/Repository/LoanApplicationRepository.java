
package com.example.demo.Repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import com.example.demo.Entity.LoanApplication;
import com.example.demo.enums.LoanStatus;

public interface LoanApplicationRepository
        extends JpaRepository<LoanApplication, Long> {

    List<LoanApplication> findByCustomerId(Long customerId);

    List<LoanApplication> findByAgentId(Long agentId);

    List<LoanApplication> findByStatus(LoanStatus status);

    List<LoanApplication> findByAgentIdAndStatus(
            Long agentId, LoanStatus status);
}
