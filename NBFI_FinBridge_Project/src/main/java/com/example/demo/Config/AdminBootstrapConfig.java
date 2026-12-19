
package com.example.demo.Config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.example.demo.Entity.User;
import com.example.demo.enums.Role;
import com.example.demo.Repository.UserRepository;

@Configuration
public class AdminBootstrapConfig {

    @Bean
    public CommandLineRunner createInitialAdmin(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.admin.email:}") String adminEmail,
            @Value("${app.admin.password:}") String adminPassword,
            @Value("${app.admin.name:}") String adminName) {

        return args -> {

            // Do not create an Admin if credentials are not configured.
            if (adminEmail.isBlank()
                    || adminPassword.isBlank()
                    || adminName.isBlank()) {
                return;
            }

            // Create the Admin only if this email does not exist.
            if (!userRepository.existsByEmail(adminEmail)) {

                User admin = new User(
                        adminName,
                        adminEmail,
                        passwordEncoder.encode(adminPassword),
                        Role.ADMIN
                );

                userRepository.save(admin);

                System.out.println("Initial Admin account created.");
            }
        };
    }
}
