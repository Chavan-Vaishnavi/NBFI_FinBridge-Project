
package com.example.demo.Controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.example.demo.Service.EmailNotificationService;

@RestController
@RequestMapping("/api/email-test")
public class EmailTestController {

    private final EmailNotificationService emailService;

    public EmailTestController(
            EmailNotificationService emailService) {
        this.emailService = emailService;
    }

    @PostMapping
    public ResponseEntity<String> testEmail(
            @RequestParam String email) {

        emailService.sendEmail(
                email,
                "FinBridge - Email Configuration Test",
                "Hello!\n\n"
                + "Your FinBridge email notification system "
                + "is working successfully.\n\n"
                + "Regards,\nFinBridge Team"
        );

        return ResponseEntity.ok(
                "Test email sent successfully.");
    }
}
