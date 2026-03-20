package com.datacenterbooking.entity;

/**
 * PaymentStatus Enum - Tracks the payment state of a job
 * Manages the financial lifecycle of each booking
 */
public enum PaymentStatus {
    // Payment has not been initiated yet
    PENDING("Pending"),
    
    // Payment has been successfully processed through Stripe
    PAID("Paid"),
    
    // Payment process was created but not yet completed
    PROCESSING("Processing"),
    
    // Payment was declined or failed to process
    FAILED("Failed"),
    
    // Payment was refunded back to the customer
    REFUNDED("Refunded");

    // Human-readable label for the payment status
    private final String label;

    // Constructor to assign label to each payment status
    PaymentStatus(String label) {
        this.label = label;
    }

    // Getter for the payment status label
    public String getLabel() {
        return label;
    }
}
