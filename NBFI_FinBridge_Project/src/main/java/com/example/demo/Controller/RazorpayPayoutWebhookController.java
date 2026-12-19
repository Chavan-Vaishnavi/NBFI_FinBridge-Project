
package com.example.demo.Controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.Service.RazorpayPayoutService;
import com.example.demo.Service.RazorpaySignatureService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@RestController
@RequestMapping("/api/webhooks")
public class RazorpayPayoutWebhookController {

    private final RazorpayPayoutService razorpayPayoutService;
    private final RazorpaySignatureService signatureService;
    private final ObjectMapper objectMapper;

    public RazorpayPayoutWebhookController(
            RazorpayPayoutService razorpayPayoutService,
            RazorpaySignatureService signatureService,
            ObjectMapper objectMapper) {

        this.razorpayPayoutService = razorpayPayoutService;
        this.signatureService = signatureService;
        this.objectMapper = objectMapper;
    }

    @PostMapping("/razorpayx")
    public ResponseEntity<?> handlePayoutWebhook(
            @RequestBody String payload,
            @RequestHeader(
                    value = "X-Razorpay-Signature",
                    required = false) String signature) {

        try {
            if (signature == null || signature.isBlank()) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body("Missing RazorpayX webhook signature");
            }

            if (!signatureService.verifyWebhookSignature(
                    payload, signature)) {

                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body("Invalid RazorpayX webhook signature");
            }

            JsonNode root = objectMapper.readTree(payload);

            String event = root.path("event").asText();

            if (event.startsWith("payout.")) {

                JsonNode payoutEntity = root.path("payload")
                        .path("payout")
                        .path("entity");

                String payoutId =
                        payoutEntity.path("id").asText();

                String status =
                        payoutEntity.path("status").asText();

                String utr =
                        payoutEntity.path("utr").asText(null);

                if (payoutId.isBlank() || status.isBlank()) {
                    return ResponseEntity.badRequest()
                            .body("Payout details are missing");
                }

                razorpayPayoutService.processPayoutWebhook(
                        payoutId, status, utr);
            }

            return ResponseEntity.ok("Payout webhook processed");

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Payout webhook processing failed");
        }
    }
}
