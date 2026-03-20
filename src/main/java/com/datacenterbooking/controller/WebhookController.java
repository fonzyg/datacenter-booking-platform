package com.datacenterbooking.controller;

import com.datacenterbooking.service.StripeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * WebhookController - Receives and processes Stripe webhook events
 * Stripe sends HTTP POST requests to this endpoint when payment events occur
 * This is how we know when a payment succeeds, fails, or is refunded
 */
@RestController
@RequestMapping("/api/webhooks")
public class WebhookController {

    // Service for processing Stripe events
    @Autowired
    private StripeService stripeService;

    /**
     * POST /api/webhooks/stripe - Receive Stripe webhook events
     * Stripe sends payment confirmations and status changes to this endpoint
     * HTTP Status 200 (OK) to acknowledge receipt to Stripe
     * 
     * @param payload the raw request body from Stripe (JSON event data)
     * @param sigHeader the Stripe signature header for security verification
     * @return ResponseEntity with HTTP 200 to acknowledge receipt
     */
    @PostMapping("/stripe")
    public ResponseEntity<?> handleStripeWebhook(
            @RequestBody String payload,
            @RequestHeader("Stripe-Signature") String sigHeader) {
        try {
            // Pass payload and signature to service for verification and processing
            stripeService.handleWebhook(payload, sigHeader);
            
            // Return HTTP 200 to confirm receipt of webhook
            return ResponseEntity.ok().build();

        } catch (Exception e) {
            // Log error but return 400 to tell Stripe retry isn't needed
            System.err.println("Webhook error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }
    }
}
