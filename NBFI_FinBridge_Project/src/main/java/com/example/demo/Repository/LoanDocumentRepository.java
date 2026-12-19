
package com.example.demo.Repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.demo.Entity.LoanDocument;

public interface LoanDocumentRepository
        extends JpaRepository<LoanDocument, Long> {

    List<LoanDocument> findByLoanApplication_Id(Long loanId);

    long countByLoanApplication_Id(Long loanId);

    long countByLoanApplication_IdAndVerificationStatusNot(
            Long loanId,
            String verificationStatus
    );

    // Find a document only if it belongs to the logged-in customer
    Optional<LoanDocument>
    findByIdAndLoanApplication_Customer_User_Id(
            Long documentId,
            Long userId
    );
}
