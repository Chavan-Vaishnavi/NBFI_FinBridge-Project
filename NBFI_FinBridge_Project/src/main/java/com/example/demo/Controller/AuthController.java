
package com.example.demo.Controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.example.demo.DTO.AgentRegisterRequest;
import com.example.demo.DTO.AuthResponse;
import com.example.demo.DTO.LoginRequest;
import com.example.demo.DTO.RegisterRequest;
import com.example.demo.Service.AuthService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> registerCustomer(
            @Valid @RequestBody RegisterRequest request) {

        AuthResponse response =
                authService.registerCustomer(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/agent/register")
    public ResponseEntity<AuthResponse> registerAgent(
            @Valid @RequestBody AgentRegisterRequest request) {

        AuthResponse response =
                authService.registerAgent(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request) {

        System.out.println(
                "========== AUTH CONTROLLER LOGIN REACHED =========="
        );

        System.out.println("Email: " + request.getEmail());

        AuthResponse response = authService.login(request);

        return ResponseEntity.ok(response);
    }
}
