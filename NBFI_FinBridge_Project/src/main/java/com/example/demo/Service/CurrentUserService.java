
package com.example.demo.Service;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.Entity.User;
import com.example.demo.Entity.Customer;
import com.example.demo.Entity.Agent;
import com.example.demo.Repository.UserRepository;
import com.example.demo.Repository.CustomerRepository;
import com.example.demo.Repository.AgentRepository;

@Service
public class CurrentUserService {

    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final AgentRepository agentRepository;

    public CurrentUserService(
            UserRepository userRepository,
            CustomerRepository customerRepository,
            AgentRepository agentRepository) {

        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.agentRepository = agentRepository;
    }

    public User getCurrentUser() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Please login first");
        }

        String email = authentication.getName();

        User user = userRepository.findByEmail(email);

        if (user == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "User not found");
        }

        return user;
    }

    public Customer getCurrentCustomer() {

        User user = getCurrentUser();

        Customer customer =
                customerRepository.findByUserId(user.getId());

        if (customer == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Customer profile not found");
        }

        return customer;
    }

    public Agent getCurrentAgent() {

        User user = getCurrentUser();

        Agent agent = agentRepository.findByUserId(user.getId());

        if (agent == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Agent profile not found");
        }

        return agent;
    }
}
