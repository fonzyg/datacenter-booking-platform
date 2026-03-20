package com.datacenterbooking.dto;

import com.datacenterbooking.entity.ServiceType;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * JobRequestDto - Data Transfer Object for incoming job creation requests
 * Used to validate and transfer client request data without exposing internal entity structure
 */
public class JobRequestDto {

    // Client ID who is requesting the service
    private Long clientId;

    // Type of service being requested (HARDWARE_INSTALL, DECOMMISSION, EMERGENCY_ONCALL)
    private ServiceType serviceType;

    // Estimated duration of the service in hours
    private int estimatedHours;

    // Description of the work to be performed or equipment details
    private String description;

    // When the client wants the service to be performed
    private LocalDateTime scheduledDateTime;

    // Additional material/disposal costs (mainly for decommission jobs)
    private BigDecimal materialCosts;

    // --- Constructors ---

    // Default no-arg constructor for JSON deserialization
    public JobRequestDto() {
    }

    // Full constructor for programmatic creation
    public JobRequestDto(Long clientId, ServiceType serviceType, int estimatedHours, 
                        String description, LocalDateTime scheduledDateTime, BigDecimal materialCosts) {
        this.clientId = clientId;
        this.serviceType = serviceType;
        this.estimatedHours = estimatedHours;
        this.description = description;
        this.scheduledDateTime = scheduledDateTime;
        this.materialCosts = materialCosts;
    }

    // --- Getters and Setters ---

    public Long getClientId() {
        return clientId;
    }

    public void setClientId(Long clientId) {
        this.clientId = clientId;
    }

    public ServiceType getServiceType() {
        return serviceType;
    }

    public void setServiceType(ServiceType serviceType) {
        this.serviceType = serviceType;
    }

    public int getEstimatedHours() {
        return estimatedHours;
    }

    public void setEstimatedHours(int estimatedHours) {
        this.estimatedHours = estimatedHours;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDateTime getScheduledDateTime() {
        return scheduledDateTime;
    }

    public void setScheduledDateTime(LocalDateTime scheduledDateTime) {
        this.scheduledDateTime = scheduledDateTime;
    }

    public BigDecimal getMaterialCosts() {
        return materialCosts;
    }

    public void setMaterialCosts(BigDecimal materialCosts) {
        this.materialCosts = materialCosts;
    }
}
