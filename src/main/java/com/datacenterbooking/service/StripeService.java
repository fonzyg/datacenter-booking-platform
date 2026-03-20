package com.datacenterbooking.service;

import com.stripe.Stripe;
import com.stripe.exception.StripeException;
import com.stripe.model.Charge;
import com.stripe.model.Event;
import com.stripe.model.EventDataObjectDeserializer;
import com.stripe.net.Webhook;
import com.datacenterbooking.entity.Job;
import com.datacenterbooking.entity.PaymentStatus;
import com.datacenterbooking.repository.JobRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * StripeService - Handles all payment processing through Stripe API
 * Manages charge creation, refunds, and webhook handling for payment confirmations
 * API key is injected from environment variable STRIPE_SECRET_KEY for security
 */
@Service
@Transactional
public class StripeService {

    // Stripe API secret key injected from application.yml
    @Value("${stripe.secret-key}")
    private String stripeSecretKey;

    // Webhook signing secret injected from application.yml
    @Value("${stripe.webhook-secret}")
    private String webhookSecret;

    // Repository for updating job payment status
    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private EmailService emailService;

    /**
     * Create a charge in Stripe for a job payment
     * Converts the amount to cents (Stripe uses smallest currency unit)
     * Sets up charge metadata linking it to the job in our system
     * 
     * @param jobId the ID of the job being paid for
     * @param amount the amount in dollars (e.g., 500.00 for $500)
     * @return the Stripe charge ID for reference and refunds
     * @throws StripeException if the API call fails
     */
    public String createCharge(Long jobId, BigDecimal amount) throws StripeException {
        // Initialize Stripe with API key before making requests
        Stripe.apiKey = stripeSecretKey;

        // Step 1: Retrieve job to get client email
        Optional<Job> jobOptional = jobRepository.findById(jobId);
        if (jobOptional.isEmpty()) {
            throw new IllegalArgumentException("Job not found with ID: " + jobId);
        }
        
        Job job = jobOptional.get();

        // Step 2: Build charge request parameters
        // Map is used to pass key-value pairs to Stripe API
        Map<String, Object> chargeParams = new HashMap<>();
        
        // Amount in cents: convert dollars to cents by multiplying by 100
        // E.g., $500.00 becomes 50000 cents
        chargeParams.put("amount", amount.multiply(new BigDecimal("100")).longValue());
        
        // Currency code (USD for US dollars)
        chargeParams.put("currency", "usd");
        
        // Email for the receipt should be sent to customer (token required for actual payment)
        chargeParams.put("description", "Data Center Booking Service - Job #" + jobId);
        
        // Metadata allows storing additional context in Stripe (visible in dashboard)
        Map<String, String> metadata = new HashMap<>();
        metadata.put("job_id", jobId.toString());
        metadata.put("client_email", job.getClient().getEmail());
        chargeParams.put("metadata", metadata);

        // Step 3: Create the charge in Stripe
        // In production, you would use a payment token from the frontend
        // For now, using a test token - replace with real token from Stripe.js on frontend
        chargeParams.put("source", "tok_visa"); // TEST TOKEN ONLY - replace with real token

        // Execute the charge creation
        Charge charge = Charge.create(chargeParams);

        // Step 4: Update job with Stripe charge ID and payment status
        job.setStripeChargeId(charge.getId());
        
        // Mark payment as PROCESSING initially
        job.setPaymentStatus(PaymentStatus.PROCESSING);
        jobRepository.save(job);

        // Step 5: Log successful charge creation (in production, use proper logging framework)
        System.out.println("Charge created: " + charge.getId() + " for Job #" + jobId);

        // Return the charge ID for client records
        return charge.getId();
    }

    /**
     * Handle Stripe webhook events for payment confirmations
     * Called by controller when Stripe sends notifications about charge status changes
     * Verifies webhook signature to ensure it's actually from Stripe
     * 
     * @param payload the raw request body from Stripe
     * @param sigHeader the signature from Stripe header for verification
     * @throws Exception if signature verification fails
     */
    public void handleWebhook(String payload, String sigHeader) throws Exception {
        // Step 1: Verify webhook signature for security
        // This ensures the request actually came from Stripe and not a hacker
        Event event = Webhook.constructEvent(payload, sigHeader, webhookSecret);

        // Step 2: Handle different event types
        switch (event.getType()) {
            // Event: charge.succeeded - Payment was successfully charged to customer
            case "charge.succeeded":
                handleChargeSucceeded(event);
                break;

            // Event: charge.failed - Payment attempt was declined or failed
            case "charge.failed":
                handleChargeFailed(event);
                break;

            // Event: charge.refunded - Payment was refunded to customer
            case "charge.refunded":
                handleChargeRefunded(event);
                break;

            // Other events we don't currently handle
            default:
                System.out.println("Unhandled event type: " + event.getType());
        }
    }

    /**
     * Internal helper: Handle charge.succeeded event
     * Updates job status to PAID and sends confirmation email
     * 
     * @param event the Stripe event object
     */
    private void handleChargeSucceeded(Event event) {
        // Step 1: Deserialize the Charge object from event data
        EventDataObjectDeserializer deserializer = event.getDataObjectDeserializer();
        Charge charge = (Charge) deserializer.getObject().orElse(null);

        if (charge == null) {
            System.out.println("Could not deserialize charge from event");
            return;
        }

        // Step 2: Extract job ID from metadata
        String jobIdStr = (String) charge.getMetadata().get("job_id");
        if (jobIdStr == null) {
            System.out.println("Job ID not found in charge metadata");
            return;
        }

        Long jobId = Long.parseLong(jobIdStr);

        // Step 3: Find job and update its payment status
        Optional<Job> jobOptional = jobRepository.findById(jobId);
        if (jobOptional.isEmpty()) {
            System.out.println("Job not found: " + jobId);
            return;
        }

        Job job = jobOptional.get();
        
        // Mark payment as PAID
        job.setPaymentStatus(PaymentStatus.PAID);
        jobRepository.save(job);

        // Step 4: Send payment receipt email to client
        emailService.sendPaymentReceipt(job, job.getClient());

        System.out.println("Payment successful for Job #" + jobId + ", Charge: " + charge.getId());
    }

    /**
     * Internal helper: Handle charge.failed event
     * Updates job payment status to FAILED and notifies client
     * 
     * @param event the Stripe event object
     */
    private void handleChargeFailed(Event event) {
        // Deserialize the failed charge
        EventDataObjectDeserializer deserializer = event.getDataObjectDeserializer();
        Charge charge = (Charge) deserializer.getObject().orElse(null);

        if (charge == null) return;

        // Extract job ID from metadata
        String jobIdStr = (String) charge.getMetadata().get("job_id");
        if (jobIdStr == null) return;

        Long jobId = Long.parseLong(jobIdStr);

        // Update job payment status to FAILED
        Optional<Job> jobOptional = jobRepository.findById(jobId);
        if (jobOptional.isPresent()) {
            Job job = jobOptional.get();
            job.setPaymentStatus(PaymentStatus.FAILED);
            jobRepository.save(job);

            System.out.println("Payment failed for Job #" + jobId + ", Charge: " + charge.getId());
        }
    }

    /**
     * Internal helper: Handle charge.refunded event
     * Updates job payment status to REFUNDED when money is returned to customer
     * 
     * @param event the Stripe event object
     */
    private void handleChargeRefunded(Event event) {
        // Deserialize the refunded charge
        EventDataObjectDeserializer deserializer = event.getDataObjectDeserializer();
        Charge charge = (Charge) deserializer.getObject().orElse(null);

        if (charge == null) return;

        // Extract job ID from metadata
        String jobIdStr = (String) charge.getMetadata().get("job_id");
        if (jobIdStr == null) return;

        Long jobId = Long.parseLong(jobIdStr);

        // Update job payment status to REFUNDED
        Optional<Job> jobOptional = jobRepository.findById(jobId);
        if (jobOptional.isPresent()) {
            Job job = jobOptional.get();
            job.setPaymentStatus(PaymentStatus.REFUNDED);
            jobRepository.save(job);

            System.out.println("Payment refunded for Job #" + jobId + ", Charge: " + charge.getId());
        }
    }

    /**
     * Refund a previously charged amount
     * Initiates a full or partial refund through Stripe
     * 
     * @param chargeId the Stripe charge ID to refund
     * @return the refund ID
     * @throws StripeException if the API call fails
     */
    public String refundCharge(String chargeId) throws StripeException {
        // Initialize Stripe with API key
        Stripe.apiKey = stripeSecretKey;

        // Retrieve the charge to refund
        Charge charge = Charge.retrieve(chargeId);

        // Create refund with empty params for full refund
        // Could add "amount" param to refund partial amounts
        Map<String, Object> params = new HashMap<>();
        
        // Execute the refund
        Charge refund = charge.refund(params);

        System.out.println("Refund created for charge: " + chargeId + ", Refund ID: " + refund.getId());

        // Return the refund ID
        return refund.getId();
    }
}
