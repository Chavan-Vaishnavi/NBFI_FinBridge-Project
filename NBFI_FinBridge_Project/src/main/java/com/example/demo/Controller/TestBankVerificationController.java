
package com.example.demo.Controller;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.DTO.CustomerBankAccountResponse;
import com.example.demo.Entity.Customer;
import com.example.demo.Entity.CustomerBankAccount;
import com.example.demo.Entity.User;
import com.example.demo.Repository.CustomerRepository;
import com.example.demo.Repository.UserRepository;
import com.example.demo.Service.CustomerBankAccountService;

@RestController
@RequestMapping("/api/customers/bank-account")
@Profile("dev")
@ConditionalOnProperty(
    name = "finbridge.bank-verification.mock-enabled",
    havingValue = "true"
)
@PreAuthorize("hasRole('CUSTOMER')")
public class TestBankVerificationController {

    private final CustomerBankAccountService bankAccountService;
    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;

    public TestBankVerificationController(
            CustomerBankAccountService bankAccountService,
            UserRepository userRepository,
            CustomerRepository customerRepository) {

        this.bankAccountService = bankAccountService;
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
    }

    @PostMapping("/test-verification")
    public ResponseEntity<CustomerBankAccountResponse>
            simulateVerification(
                @AuthenticationPrincipal UserDetails userDetails) {

        User user = userRepository.findByEmail(
                userDetails.getUsername());

        if (user == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Logged-in user not found."
            );
        }

        Customer customer =
                customerRepository.findByUserId(user.getId());

        if (customer == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Customer profile not found."
            );
        }

        CustomerBankAccount account =
                bankAccountService.simulateTestVerification(
                        customer.getId());

        return ResponseEntity.ok(
                new CustomerBankAccountResponse(account));
    }
}
