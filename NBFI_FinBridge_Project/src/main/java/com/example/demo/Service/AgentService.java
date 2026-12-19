
package com.example.demo.Service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.Entity.Agent;
import com.example.demo.Entity.LoanApplication;
import com.example.demo.Entity.User;
import com.example.demo.enums.LoanStatus;
import com.example.demo.Repository.AgentRepository;
import com.example.demo.Repository.LoanApplicationRepository;
import com.example.demo.Repository.UserRepository;

@Service
public class AgentService {

    @Autowired
    private AgentRepository agentRepository;

    @Autowired
    private LoanApplicationRepository loanRepository;

    @Autowired
    private LoanDocumentService documentService;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private UserRepository userRepository;

    public Agent saveAgent(Agent agent) {

        if (agentRepository.existsByEmployeeId(agent.getEmployeeId())) {
            throw new RuntimeException("Employee ID already exists");
        }

        return agentRepository.save(agent);
    }

    public Agent getAgentByUserId(Long userId) {
        return agentRepository.findByUserId(userId);
    }

    public List<Agent> getAllAgents() {
        return agentRepository.findAll();
    }

    // ==========================================
    // ADMIN: ASSIGN AGENT TO LOAN
    // ==========================================

    public LoanApplication assignAgent(Long loanId, Long agentId) {

        LoanApplication loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new RuntimeException("Loan not found"));

        Agent agent = agentRepository.findById(agentId)
                .orElseThrow(() -> new RuntimeException("Agent not found"));

        loan.setAgent(agent);
        loan.setStatus(LoanStatus.PENDING_AGENT_VERIFICATION);

        LoanApplication savedLoan = loanRepository.save(loan);

        // Notify assigned agent
        if (agent.getUser() != null) {

            notificationService.sendNotification(
                    agent.getUser(),
                    "A new loan application (ID: "
                            + savedLoan.getId()
                            + ") has been assigned to you. Please verify the required documents."
            );
        }

        return savedLoan;
    }

    // ==========================================
    // AGENT: VERIFY AND FORWARD LOAN TO ADMIN
    // ==========================================

    public LoanApplication verifyLoan(Long loanId, Long agentId) {

        LoanApplication loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new RuntimeException("Loan not found"));

        // Verify loan belongs to logged-in agent
        if (loan.getAgent() == null ||
                !loan.getAgent().getId().equals(agentId)) {

            throw new RuntimeException(
                    "Loan is not assigned to this agent"
            );
        }

        // Verify loan status
        if (loan.getStatus() != LoanStatus.PENDING_AGENT_VERIFICATION) {

            throw new RuntimeException(
                    "Loan is not pending verification"
            );
        }

        // Verify all five required document types
        boolean allDocumentsVerified =
                documentService.areAllRequiredDocumentsVerified(
                        loanId,
                        agentId
                );

        if (!allDocumentsVerified) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "All five required document types must be uploaded "
                    + "and verified by an agent before forwarding this "
                    + "loan to Admin."
            );
        }

        // Forward loan to Admin
        loan.setStatus(LoanStatus.VERIFIED_BY_AGENT);

        LoanApplication savedLoan = loanRepository.save(loan);

        // Notify all Admin users
        List<User> users = userRepository.findAll();

        for (User user : users) {

            if (user.getRole() != null &&
                    "ADMIN".equalsIgnoreCase(user.getRole().toString())) {

                notificationService.sendNotification(
                        user,
                        "Loan application (ID: "
                                + savedLoan.getId()
                                + ") has been verified by the assigned agent "
                                + "and is ready for Admin review."
                );
            }
        }

        return savedLoan;
    }
}
