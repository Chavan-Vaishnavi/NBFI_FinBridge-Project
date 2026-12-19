package com.example.demo.Service;

import java.time.LocalDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.HttpStatus;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.web.server.ResponseStatusException;

import com.example.demo.Entity.Agent;
import com.example.demo.Entity.AgentInvitation;
import com.example.demo.Entity.Customer;
import com.example.demo.Entity.User;

import com.example.demo.DTO.AgentRegisterRequest;
import com.example.demo.DTO.AuthResponse;
import com.example.demo.DTO.LoginRequest;
import com.example.demo.DTO.RegisterRequest;

import com.example.demo.enums.Role;

import com.example.demo.Repository.AgentInvitationRepository;
import com.example.demo.Repository.AgentRepository;
import com.example.demo.Repository.CustomerRepository;
import com.example.demo.Repository.UserRepository;

import com.example.demo.security.JwtService;

@Service
public class AuthService {

    private static final Logger logger =
            LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final AgentRepository agentRepository;
    private final AgentInvitationRepository invitationRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final EmailNotificationService emailNotificationService;
    private final NotificationService notificationService;

    public AuthService(
            UserRepository userRepository,
            CustomerRepository customerRepository,
            AgentRepository agentRepository,
            AgentInvitationRepository invitationRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            EmailNotificationService emailNotificationService,
            NotificationService notificationService) {

        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.agentRepository = agentRepository;
        this.invitationRepository = invitationRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.emailNotificationService = emailNotificationService;
        this.notificationService = notificationService;
    }

    // CUSTOMER REGISTRATION
    @Transactional
    public AuthResponse registerCustomer(RegisterRequest request) {

        String email = request.getEmail().trim().toLowerCase();

        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email already registered"
            );
        }

        User user = new User(
                request.getName(),
                email,
                passwordEncoder.encode(request.getPassword()),
                Role.CUSTOMER
        );

        userRepository.save(user);

        Customer customer = new Customer();
        customer.setUser(user);
        customer.setPhone(request.getPhone());
        customer.setAddress(request.getAddress());
        customer.setCity(request.getCity());
        customer.setState(request.getState());

        customerRepository.save(customer);

        // Create welcome in-app notification
        try {
            notificationService.sendNotification(
                    user,
                    "Welcome to FinBridge, " + user.getName()
                            + "! Your customer account has been created successfully."
            );
        } catch (Exception e) {
            logger.error(
                    "Failed to create welcome notification for {}",
                    email,
                    e
            );
        }

        // Send welcome email
        try {
            String subject = "Welcome to FinBridge!";

            String message =
                    "Dear " + user.getName() + ",\n\n"
                            + "Welcome to FinBridge!\n\n"
                            + "Your customer account has been registered successfully.\n\n"
                            + "You can now log in to your FinBridge account "
                            + "and explore our loan services.\n\n"
                            + "Thank you for choosing FinBridge.\n\n"
                            + "Regards,\n"
                            + "FinBridge Team";

            emailNotificationService.sendEmail(
                    user.getEmail(),
                    subject,
                    message
            );

            logger.info(
                    "Welcome email sent successfully to {}",
                    email
            );

        } catch (Exception e) {
            logger.error(
                    "Customer registered, but welcome email failed for {}",
                    email,
                    e
            );
        }

        return createAuthResponse(user);
    }

    // AGENT REGISTRATION
    @Transactional
    public AuthResponse registerAgent(AgentRegisterRequest request) {

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email already registered"
            );
        }

        if (request.getEmployeeId() == null
                || request.getEmployeeId().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Employee ID is required"
            );
        }

        if (agentRepository.existsByEmployeeId(request.getEmployeeId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Employee ID already exists"
            );
        }

        AgentInvitation invitation = invitationRepository
                .findByInvitationCodeAndUsedFalse(request.getInvitationCode())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid invitation code"
                ));

        if (invitation.getExpiryDate() == null
                || invitation.getExpiryDate().isBefore(LocalDateTime.now())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invitation code has expired"
            );
        }

        User user = new User(
                request.getName(),
                request.getEmail(),
                passwordEncoder.encode(request.getPassword()),
                Role.AGENT
        );

        userRepository.save(user);

        Agent agent = new Agent();

        agent.setUser(user);
        agent.setPhone(request.getPhone());
        agent.setEmployeeId(request.getEmployeeId());
        agent.setBranch(request.getBranch());

        // Save the invitation code used during registration
        agent.setInvitationCode(invitation.getInvitationCode());

        agentRepository.save(agent);

        // Mark invitation as used
        invitation.setUsed(true);
        invitationRepository.save(invitation);

        return createAuthResponse(user);
    }

    // LOGIN
    public AuthResponse login(LoginRequest request) {

        String email = request.getEmail().trim().toLowerCase();

        User existingUser = userRepository.findByEmail(email);

        if (existingUser == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Account not registered. Please register first, then log in."
            );
        }

        Authentication authentication =
                authenticationManager.authenticate(
                        new UsernamePasswordAuthenticationToken(
                                email,
                                request.getPassword()
                        )
                );

        User user = userRepository.findByEmail(authentication.getName());

        if (user == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid login details."
            );
        }

        return createAuthResponse(user);
    }

    // GENERATE AUTH RESPONSE
    private AuthResponse createAuthResponse(User user) {

        String token = jwtService.generateToken(
                user.getEmail(),
                user.getRole().name()
        );

        return new AuthResponse(
                token,
                user.getName(),
                user.getEmail(),
                user.getRole().name()
        );
    }
}