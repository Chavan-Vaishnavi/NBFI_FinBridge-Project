
package com.example.demo.Controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.example.demo.Entity.Customer;
import com.example.demo.Entity.LoanApplication;
import com.example.demo.Service.CurrentUserService;
import com.example.demo.Service.LoanService;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {

    private final CurrentUserService currentUserService;
    private final LoanService loanService;

    public CustomerController(
            CurrentUserService currentUserService,
            LoanService loanService) {
        this.currentUserService = currentUserService;
        this.loanService = loanService;
    }

    // Get logged-in customer's profile
    @GetMapping("/profile")
    public ResponseEntity<Customer> getMyProfile() {

        Customer customer = currentUserService.getCurrentCustomer();

        return ResponseEntity.ok(customer);
    }

    // Get logged-in customer's loans
    @GetMapping("/my-loans")
    public ResponseEntity<List<LoanApplication>> getMyLoans() {

        Customer customer = currentUserService.getCurrentCustomer();

        List<LoanApplication> loans =
                loanService.getCustomerLoans(customer.getId());

        return ResponseEntity.ok(loans);
    }
}
