
package com.example.demo.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import org.springframework.stereotype.Component;

import com.example.demo.Config.RazorpayProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
public class RazorpayApiClient {

    private final RazorpayProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public RazorpayApiClient(
            RazorpayProperties properties,
            ObjectMapper objectMapper) {

        this.properties = properties;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newHttpClient();
    }

    public JsonNode post(String path, JsonNode body) {
        return send("POST", path, body);
    }

    public JsonNode get(String path) {
        return send("GET", path, null);
    }

    private JsonNode send(
            String method,
            String path,
            JsonNode body) {

        try {
            validateCredentials();

            String authorization = createAuthorization();

            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(properties.getBaseUrl() + path))
                    .header("Authorization", authorization)
                    .header("Content-Type", "application/json");

            if ("POST".equalsIgnoreCase(method)) {
                builder.POST(HttpRequest.BodyPublishers.ofString(
                        objectMapper.writeValueAsString(body)));
            } else {
                builder.GET();
            }

            HttpResponse<String> response = httpClient.send(
                    builder.build(),
                    HttpResponse.BodyHandlers.ofString());

            JsonNode responseJson =
                    objectMapper.readTree(response.body());

            if (response.statusCode() < 200
                    || response.statusCode() >= 300) {

                String message = responseJson
                        .path("error")
                        .path("description")
                        .asText("Razorpay API request failed.");

                throw new RuntimeException(
                        "Razorpay error: " + message);
            }

            return responseJson;

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new RuntimeException(
                    "Razorpay request was interrupted.", e);

        } catch (Exception e) {

            if (e instanceof RuntimeException) {
                throw (RuntimeException) e;
            }

            throw new RuntimeException(
                    "Unable to communicate with Razorpay.", e);
        }
    }

    public JsonNode postWithHeader(
            String path,
            JsonNode body,
            String headerName,
            String headerValue) {

        try {
            validateCredentials();

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(properties.getBaseUrl() + path))
                    .header("Authorization", createAuthorization())
                    .header("Content-Type", "application/json")
                    .header(headerName, headerValue)
                    .POST(HttpRequest.BodyPublishers.ofString(
                            objectMapper.writeValueAsString(body)))
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString());

            JsonNode responseJson =
                    objectMapper.readTree(response.body());

            if (response.statusCode() < 200
                    || response.statusCode() >= 300) {

                String message = responseJson
                        .path("error")
                        .path("description")
                        .asText("Razorpay request failed.");

                throw new RuntimeException(
                        "Razorpay error: " + message);
            }

            return responseJson;

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new RuntimeException(
                    "Razorpay request was interrupted.", e);

        } catch (Exception e) {

            if (e instanceof RuntimeException) {
                throw (RuntimeException) e;
            }

            throw new RuntimeException(
                    "Unable to create Razorpay payout.", e);
        }
    }

    private void validateCredentials() {

        if (properties.getKeyId() == null
                || properties.getKeyId().isBlank()
                || properties.getKeySecret() == null
                || properties.getKeySecret().isBlank()) {

            throw new IllegalStateException(
                    "Razorpay API keys are not configured.");
        }
    }

    private String createAuthorization() {

        String credentials = properties.getKeyId()
                + ":" + properties.getKeySecret();

        return "Basic " + Base64.getEncoder()
                .encodeToString(
                        credentials.getBytes(StandardCharsets.UTF_8));
    }
}
