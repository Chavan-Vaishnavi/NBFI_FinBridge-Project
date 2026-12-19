
package com.example.demo.Controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.example.demo.DTO.CreateRazorpayOrderResponse;
import com.example.demo.DTO.DemoEmiPaymentResponse;
import com.example.demo.DTO.VerifyRazorpayPaymentRequest;
import com.example.demo.Service.RazorpayPaymentService;
import com.example.demo.Service.RazorpaySignatureService;
import com.example.demo.Service.DemoEmiPaymentService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/payments/razorpay")
public class RazorpayPaymentController {

    private final RazorpayPaymentService paymentService;
    private final RazorpaySignatureService signatureService;
    private final DemoEmiPaymentService demoEmiPaymentService;

    public RazorpayPaymentController(
            RazorpayPaymentService paymentService,
            RazorpaySignatureService signatureService,
            DemoEmiPaymentService demoEmiPaymentService) {

        this.paymentService = paymentService;
        this.signatureService = signatureService;
        this.demoEmiPaymentService = demoEmiPaymentService;
    }

    // 1. CREATE RAZORPAY ORDER FOR CARD PAYMENT
    @PostMapping("/create-order/{repaymentScheduleId}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<CreateRazorpayOrderResponse> createOrder(
            @PathVariable Long repaymentScheduleId,
            Authentication authentication) {

        CreateRazorpayOrderResponse response =
                paymentService.createOrder(
                        repaymentScheduleId,
                        authentication.getName());

        return ResponseEntity.ok(response);
    }

    // 2. VERIFY REAL RAZORPAY PAYMENT
    @PostMapping("/verify")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<String> verifyPayment(
            @Valid @RequestBody VerifyRazorpayPaymentRequest request,
            Authentication authentication) {

        String result = paymentService.verifyAndCompletePayment(
                request,
                signatureService,
                authentication.getName());

        return ResponseEntity.ok(result);
    }

    // 3. CREATE DEMO QR PAYMENT
    @PostMapping("/demo/create/{repaymentScheduleId}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<DemoEmiPaymentResponse> createDemoPayment(
            @PathVariable Long repaymentScheduleId,
            Authentication authentication) {

        DemoEmiPaymentResponse response =
                demoEmiPaymentService.createDemoPayment(
                        repaymentScheduleId,
                        authentication.getName());

        return ResponseEntity.ok(response);
    }

    // 4. CONFIRM SIMULATED DEMO PAYMENT
    @PostMapping("/demo/confirm/{transactionReference}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<DemoEmiPaymentResponse> confirmDemoPayment(
            @PathVariable String transactionReference,
            Authentication authentication) {

        DemoEmiPaymentResponse response =
                demoEmiPaymentService.confirmDemoPayment(
                        transactionReference,
                        authentication.getName());

        return ResponseEntity.ok(response);
    }
}
