package com.datacenterbooking.entity;

/**
 * JobStatus Enum - Tracks the lifecycle state of a booking/job
 * Represents different stages of job execution from creation to completion
 */
public enum JobStatus {
    // Job created but not yet confirmed by client
    PENDING("Pending"),
    
    // Job confirmed and scheduled for execution
    SCHEDULED("Scheduled"),
    
    // Job is currently being executed by the technician
    IN_PROGRESS("In Progress"),
    
    // Job has been completed successfully
    COMPLETED("Completed"),
    
    // Job was cancelled and will not be executed
    CANCELLED("Cancelled");

    // Human-readable label for the job status
    private final String label;

    // Constructor to assign label to each status
    JobStatus(String label) {
        this.label = label;
    }

    // Getter for the status label
    public String getLabel() {
        return label;
    }
}
