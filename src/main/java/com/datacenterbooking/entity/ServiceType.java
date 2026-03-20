package com.datacenterbooking.entity;

/**
 * ServiceType Enum - Defines all available data center services
 * Used to categorize job types and apply appropriate pricing strategies
 */
public enum ServiceType {
    // Hardware installation service - includes setup verification and testing
    HARDWARE_INSTALL("Hardware Installation"),
    
    // Decommissioning service - removal and secure disposal of equipment
    DECOMMISSION("Equipment Decommission"),
    
    // Emergency on-call support service - 24/7 availability with fixed monthly rate
    EMERGENCY_ONCALL("Emergency On-Call");

    // Human-readable label for the service type
    private final String label;

    // Constructor to assign label to each service type
    ServiceType(String label) {
        this.label = label;
    }

    // Getter for the service label
    public String getLabel() {
        return label;
    }
}
