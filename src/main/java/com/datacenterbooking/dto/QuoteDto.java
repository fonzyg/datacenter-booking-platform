package com.datacenterbooking.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * QuoteDto - Data Transfer Object for pricing quotes sent to clients
 * Contains breakdown of costs and pricing information for client review
 */
public class QuoteDto {

    // Job ID this quote is associated with
    private Long jobId;

    // Base service fee (e.g., $300 for hardware install, $250 for decommission)
    private BigDecimal baseFee;

    // Hourly rate multiplied by estimated hours
    private BigDecimal laborCost;

    // Hourly rate used for calculation
    private BigDecimal hourlyRate;

    // Estimated hours for the service
    private int estimatedHours;

    // Material costs (for decommission jobs)
    private BigDecimal materialCosts;

    // Total quote amount (baseFee + laborCost + materialCosts)
    private BigDecimal totalPrice;

    // Description of what's included in this quote
    private String description;

    // When this quote was generated
    private LocalDateTime generatedAt;

    // Quote validity period (in days) after which it expires
    private int validityDays;

    // --- Constructors ---

    // Default no-arg constructor
    public QuoteDto() {
        this.generatedAt = LocalDateTime.now();
        this.validityDays = 30; // Quotes valid for 30 days by default
    }

    // Constructor with essential quote information
    public QuoteDto(Long jobId, BigDecimal baseFee, BigDecimal laborCost, BigDecimal hourlyRate,
                    int estimatedHours, BigDecimal materialCosts, BigDecimal totalPrice, String description) {
        this();
        this.jobId = jobId;
        this.baseFee = baseFee;
        this.laborCost = laborCost;
        this.hourlyRate = hourlyRate;
        this.estimatedHours = estimatedHours;
        this.materialCosts = materialCosts;
        this.totalPrice = totalPrice;
        this.description = description;
    }

    // --- Getters and Setters ---

    public Long getJobId() {
        return jobId;
    }

    public void setJobId(Long jobId) {
        this.jobId = jobId;
    }

    public BigDecimal getBaseFee() {
        return baseFee;
    }

    public void setBaseFee(BigDecimal baseFee) {
        this.baseFee = baseFee;
    }

    public BigDecimal getLaborCost() {
        return laborCost;
    }

    public void setLaborCost(BigDecimal laborCost) {
        this.laborCost = laborCost;
    }

    public BigDecimal getHourlyRate() {
        return hourlyRate;
    }

    public void setHourlyRate(BigDecimal hourlyRate) {
        this.hourlyRate = hourlyRate;
    }

    public int getEstimatedHours() {
        return estimatedHours;
    }

    public void setEstimatedHours(int estimatedHours) {
        this.estimatedHours = estimatedHours;
    }

    public BigDecimal getMaterialCosts() {
        return materialCosts;
    }

    public void setMaterialCosts(BigDecimal materialCosts) {
        this.materialCosts = materialCosts;
    }

    public BigDecimal getTotalPrice() {
        return totalPrice;
    }

    public void setTotalPrice(BigDecimal totalPrice) {
        this.totalPrice = totalPrice;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDateTime getGeneratedAt() {
        return generatedAt;
    }

    public void setGeneratedAt(LocalDateTime generatedAt) {
        this.generatedAt = generatedAt;
    }

    public int getValidityDays() {
        return validityDays;
    }

    public void setValidityDays(int validityDays) {
        this.validityDays = validityDays;
    }
}
