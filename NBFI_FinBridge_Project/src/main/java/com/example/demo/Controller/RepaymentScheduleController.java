
package com.example.demo.Controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import org.springframework.web.server.ResponseStatusException;

import com.example.demo.Entity.User;
import com.example.demo.Entity.Customer;
import com.example.demo.Entity.Agent;
import com.example.demo.Entity.LoanApplication;

import com.example.demo.DTO.RepaymentScheduleResponse;

import com.example.demo.Repository.UserRepository;
import com.example.demo.Repository.CustomerRepository;
import com.example.demo.Repository.AgentRepository;
import com.example.demo.Repository.LoanApplicationRepository;

import com.example.demo.Service.RepaymentScheduleService;

@RestController
@RequestMapping("/api/repayments")
@CrossOrigin(origins = "http://localhost:5173")
public class RepaymentScheduleController {

    private final RepaymentScheduleService scheduleService;
    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final AgentRepository agentRepository;
    private final LoanApplicationRepository loanRepository;

    public RepaymentScheduleController(
            RepaymentScheduleService scheduleService,
            UserRepository userRepository,
            CustomerRepository customerRepository,
            AgentRepository agentRepository,
            LoanApplicationRepository loanRepository) {

        this.scheduleService = scheduleService;
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.agentRepository = agentRepository;
        this.loanRepository = loanRepository;
    }

    // CUSTOMER: View all EMI schedules for their own loans
    @GetMapping("/my-schedules")
    @PreAuthorize("hasRole('CUSTOMER')")
    public List<RepaymentScheduleResponse> getMySchedules(
            Authentication authentication) {

        User user = getLoggedInUser(authentication);

        Customer customer =
                customerRepository.findByUserId(user.getId());

        if (customer == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Customer profile not found");
        }

        List<LoanApplication> loans =
                loanRepository.findByCustomerId(customer.getId());

        return scheduleService.getSchedulesForLoans(loans);
    }

    // AGENT: View EMI schedules for all assigned customers
    @GetMapping("/assigned-schedules")
    @PreAuthorize("hasRole('AGENT')")
    public List<RepaymentScheduleResponse> getAssignedSchedules(
            Authentication authentication) {

        User user = getLoggedInUser(authentication);

        Agent agent =
                agentRepository.findByUserId(user.getId());

        if (agent == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Agent profile not found");
        }

        List<LoanApplication> loans =
                loanRepository.findByAgentId(agent.getId());

        return scheduleService.getSchedulesForLoans(loans);
    }

    // ADMIN: View EMI schedules for all loans
    @GetMapping("/all-schedules")
    @PreAuthorize("hasRole('ADMIN')")
    public List<RepaymentScheduleResponse> getAllSchedules() {

        List<LoanApplication> loans = loanRepository.findAll();

        return scheduleService.getSchedulesForLoans(loans);
    }

    // CUSTOMER / ASSIGNED AGENT / ADMIN:
    // View EMI schedule for a particular loan
    @GetMapping("/loan/{loanId}")
    @PreAuthorize("hasAnyRole('CUSTOMER','AGENT','ADMIN')")
    public List<RepaymentScheduleResponse> getLoanSchedule(
            @PathVariable Long loanId,
            Authentication authentication) {

        User user = getLoggedInUser(authentication);

        LoanApplication loan = loanRepository.findById(loanId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Loan not found"));

        boolean allowed = false;

        if (hasRole(authentication, "ADMIN")) {
            allowed = true;
        }

        if (hasRole(authentication, "CUSTOMER")) {

            Customer customer =
                    customerRepository.findByUserId(user.getId());

            allowed = customer != null
                    && loan.getCustomer().getId()
                            .equals(customer.getId());
        }

        if (hasRole(authentication, "AGENT")) {

            Agent agent =
                    agentRepository.findByUserId(user.getId());

            allowed = agent != null
                    && loan.getAgent() != null
                    && loan.getAgent().getId()
                            .equals(agent.getId());
        }

        if (!allowed) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not authorized to view this EMI schedule");
        }

        return scheduleService.getSchedule(loanId);
    }

    private User getLoggedInUser(
            Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication required");
        }

        User user = userRepository.findByEmail(
                authentication.getName());

        if (user == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Logged-in user not found");
        }

        return user;
    }

    private boolean hasRole(
            Authentication authentication,
            String role) {

        return authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority()
                                .equals("ROLE_" + role));
    }
}