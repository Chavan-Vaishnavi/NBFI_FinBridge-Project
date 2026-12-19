
package com.example.demo.Controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.example.demo.Service.RazorpayWebhookService;

@RestController
@RequestMapping("/api/razorpay")
public class RazorpayWebhookController {

    private final RazorpayWebhookService webhookService;

    public RazorpayWebhookController(
            RazorpayWebhookService webhookService) {
        this.webhookService = webhookService;
    }

    @PostMapping("/payment-webhook")
    public ResponseEntity<String> handlePaymentWebhook(
            @RequestBody String payload,
            @RequestHeader(
                value = "X-Razorpay-Signature",
                required = false
            ) String signature,
            @RequestHeader(
                value = "X-Razorpay-Event-Id",
                required = false
            ) String eventId) {

        try {
            webhookService.processPaymentWebhook(
                payload, signature, eventId
            );

            return ResponseEntity.ok("Webhook received successfully");

        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Invalid webhook signature");

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Webhook processing failed");
        }
    }
}