package com.eventmgmt.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Map;

/**
 * Lightweight HTTP client wrapping Razorpay's Orders and Payments REST APIs using
 * Spring {@link RestClient} and Basic authentication with server-side credentials.
 */
@Service
public class RazorpayGateway {

    private final RestClient client;
    private final String keyId;
    private final String keySecret;

    public RazorpayGateway(RestClient.Builder builder,
                           @Value("${razorpay.key-id:}") String keyId,
                           @Value("${razorpay.key-secret:}") String keySecret) {
        this.client = builder.baseUrl("https://api.razorpay.com/v1").build();
        this.keyId = keyId;
        this.keySecret = keySecret;
    }

    /** Returns the configured public Razorpay Key ID passed to Checkout. */
    public String keyId() {
        return keyId;
    }

    /** Ensures both Razorpay API key ID and secret are configured before calling the API. */
    public void requireConfigured() {
        if (keyId.isBlank() || keySecret.isBlank()) {
            throw new IllegalStateException("Razorpay is not configured. Set RAZORPAY_KEY_ID and RAZORPAY_KEY_SECRET.");
        }
    }

    /** Creates a server-side Razorpay order with optional Route transfer instructions. */
    @SuppressWarnings("unchecked")
    public Map<String, Object> createOrder(Map<String, Object> body) {
        requireConfigured();
        return client.post()
                .uri("/orders")
                .headers(h -> h.setBasicAuth(keyId, keySecret))
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);
    }

    /** Fetches payment details directly from Razorpay to verify capture status and amount. */
    @SuppressWarnings("unchecked")
    public Map<String, Object> fetchPayment(String paymentId) {
        requireConfigured();
        return client.get()
                .uri("/payments/{id}", paymentId)
                .headers(h -> h.setBasicAuth(keyId, keySecret))
                .retrieve()
                .body(Map.class);
    }
}
