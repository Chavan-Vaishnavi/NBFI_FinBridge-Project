
package com.example.demo.Controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import com.example.demo.DTO.CustomerBankAccountRequest;
import com.example.demo.DTO.CustomerBankAccountResponse;
import com.example.demo.Entity.Customer;
import com.example.demo.Entity.CustomerBankAccount;
import com.example.demo.Entity.User;
import com.example.demo.Repository.CustomerRepository;
import com.example.demo.Repository.UserRepository;
import com.example.demo.Service.CustomerBankAccountService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/customers/bank-account")
@CrossOrigin(origins = "http://localhost:5173")
@PreAuthorize("hasRole('CUSTOMER')")
@Validated
public class CustomerBankAccountController {

    private final CustomerBankAccountService bankAccountService;
    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;

    public CustomerBankAccountController(
            CustomerBankAccountService bankAccountService,
            UserRepository userRepository,
            CustomerRepository customerRepository) {

        this.bankAccountService = bankAccountService;
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
    }

    private Customer getLoggedInCustomer(UserDetails userDetails) {

        User user = userRepository.findByEmail(
                userDetails.getUsername());

        if (user == null) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Logged-in user not found."
            );
        }

        Customer customer =
                customerRepository.findByUserId(user.getId());

        if (customer == null) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Customer profile not found."
            );
        }

        return customer;
    }

    @PostMapping
    public ResponseEntity<CustomerBankAccountResponse> saveBankAccount(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody CustomerBankAccountRequest request) {

        Customer customer = getLoggedInCustomer(userDetails);

        CustomerBankAccount account =
                bankAccountService.saveBankAccount(
                        customer,
                        request.getAccountHolderName(),
                        request.getBankName(),
                        request.getAccountNumber(),
                        request.getIfscCode(),
                        request.getAccountType()
                );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new CustomerBankAccountResponse(account));
    }

    @GetMapping
    public ResponseEntity<CustomerBankAccountResponse> getBankAccount(
            @AuthenticationPrincipal UserDetails userDetails) {

        Customer customer = getLoggedInCustomer(userDetails);

        CustomerBankAccount account =
                bankAccountService.getBankAccount(customer.getId());

        return ResponseEntity.ok(
                new CustomerBankAccountResponse(account));
    }
}
