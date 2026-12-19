
package com.example.demo.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.stereotype.Service;

import com.example.demo.Config.RazorpayProperties;

@Service
public class RazorpaySignatureService {

    private final RazorpayProperties properties;

    public RazorpaySignatureService(
            RazorpayProperties properties) {
        this.properties = properties;
    }

    public boolean verifyPaymentSignature(
            String orderId,
            String paymentId,
            String receivedSignature) {

        try {
            if (orderId == null || paymentId == null
                    || receivedSignature == null
                    || properties.getKeySecret() == null
                    || properties.getKeySecret().isBlank()) {
                return false;
            }

            String message = orderId + "|" + paymentId;

            Mac mac = Mac.getInstance("HmacSHA256");

            SecretKeySpec secretKey = new SecretKeySpec(
                    properties.getKeySecret()
                            .getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256");

            mac.init(secretKey);

            byte[] expectedBytes = mac.doFinal(
                    message.getBytes(StandardCharsets.UTF_8));

            byte[] receivedBytes = HexFormat.of().parseHex(
                    receivedSignature);

            return MessageDigest.isEqual(
                    expectedBytes, receivedBytes);

        } catch (Exception e) {
            return false;
        }
    }

    public boolean verifyWebhookSignature(
            String rawBody,
            String receivedSignature) {

        try {
            if (rawBody == null || receivedSignature == null
                    || properties.getWebhookSecret() == null
                    || properties.getWebhookSecret().isBlank()) {
                return false;
            }

            Mac mac = Mac.getInstance("HmacSHA256");

            SecretKeySpec secretKey = new SecretKeySpec(
                    properties.getWebhookSecret()
                            .getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256");

            mac.init(secretKey);

            byte[] expectedBytes = mac.doFinal(
                    rawBody.getBytes(StandardCharsets.UTF_8));

            byte[] receivedBytes = HexFormat.of().parseHex(
                    receivedSignature);

            return MessageDigest.isEqual(
                    expectedBytes, receivedBytes);

        } catch (Exception e) {
            return false;
        }
    }
}
