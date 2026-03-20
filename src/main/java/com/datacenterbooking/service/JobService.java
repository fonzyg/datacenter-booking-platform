package com.datacenterbooking.service;

import com.datacenterbooking.dto.JobRequestDto;
import com.datacenterbooking.dto.QuoteDto;
import com.datacenterbooking.entity.*;
import com.datacenterbooking.repository.ClientRepository;
import com.datacenterbooking.repository.JobRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * JobService - Business logic layer for job management
 * Handles job creation, pricing calculations, status updates, and retrieval
 * All methods are transactional to ensure data consistency
 */
@Service
@Transactional
public class JobService {

    // Pricing constants for different service types
    // Base fees are charged regardless of hours worked
    private static final BigDecimal HARDWARE_INSTALL_BASE_FEE = new BigDecimal("300.00");
    private static final BigDecimal HARDWARE_INSTALL_HOURLY_RATE = new BigDecimal("120.00");

    private static final BigDecimal DECOMMISSION_BASE_FEE = new BigDecimal("250.00");
    private static final BigDecimal DECOMMISSION_HOURLY_RATE = new BigDecimal("110.00");

    private static final BigDecimal EMERGENCY_ONCALL_MONTHLY_FEE = new BigDecimal("2000.00");

    // Repositories for database access
    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private ClientRepository clientRepository;

    // External services for email and SMS notifications
    @Autowired
    private EmailService emailService;

    @Autowired
    private SmsService smsService;

    /**
     * Create a new job booking for a client
     * Validates the request, generates a quote, saves the job to database, sends notifications
     * 
     * @param requestDto contains client ID, service type, hours, description, and schedule
     * @return QuoteDto containing the pricing breakdown for client confirmation
     * @throws IllegalArgumentException if client not found or data is invalid
     */
    public QuoteDto createJob(JobRequestDto requestDto) {
        // Step 1: Retrieve the client from database by ID
        // Optional wrapper is used to safely handle cases where client doesn't exist
        Optional<Client> clientOptional = clientRepository.findById(requestDto.getClientId());
        
        // If client doesn't exist, throw descriptive error
        if (clientOptional.isEmpty()) {
            throw new IllegalArgumentException("Client not found with ID: " + requestDto.getClientId());
        }
        
        // Unwrap the client from Optional
        Client client = clientOptional.get();

        // Step 2: Generate pricing quote based on service type and hours
        QuoteDto quote = generateQuote(requestDto);

        // Step 3: Create new Job entity and populate with request data
        Job job = new Job();
        job.setClient(client);
        job.setServiceType(requestDto.getServiceType());
        job.setDescription(requestDto.getDescription());
        job.setEstimatedHours(requestDto.getEstimatedHours());
        job.setScheduledDateTime(requestDto.getScheduledDateTime());
        job.setQuotedPrice(quote.getTotalPrice());
        
        // Set material costs if provided (mainly for decommission jobs)
        if (requestDto.getMaterialCosts() != null) {
            job.setMaterialCosts(requestDto.getMaterialCosts());
        }

        // Steps 4-5: Persist job to database (auto-increment ID is generated)
        Job savedJob = jobRepository.save(job);
        quote.setJobId(savedJob.getId());

        // Step 6: Send confirmation emails and SMS notifications to client
        emailService.sendQuote(savedJob, client, quote);
        smsService.sendSMS(client.getPhoneNumber(), 
            "Quote generated for " + requestDto.getServiceType().getLabel() + 
            ": $" + quote.getTotalPrice());

        // Return quote DTO with job ID for client reference
        return quote;
    }

    /**
     * Calculate pricing for a service based on service type and duration
     * Implements pricing strategies specific to each service type
     * 
     * @param requestDto contains service type, hours, and material costs
     * @return QuoteDto with calculated base fee, labor cost, and total
     */
    public QuoteDto generateQuote(JobRequestDto requestDto) {
        QuoteDto quote = new QuoteDto();
        BigDecimal totalPrice = BigDecimal.ZERO;

        // Switch based on service type to apply appropriate pricing formula
        switch (requestDto.getServiceType()) {
            // HARDWARE_INSTALL pricing: base fee + (hourly rate * hours)
            case HARDWARE_INSTALL:
                quote.setBaseFee(HARDWARE_INSTALL_BASE_FEE);
                quote.setHourlyRate(HARDWARE_INSTALL_HOURLY_RATE);
                
                // Calculate labor cost: hourly rate * estimated hours
                BigDecimal laborCost = HARDWARE_INSTALL_HOURLY_RATE
                    .multiply(new BigDecimal(requestDto.getEstimatedHours()));
                quote.setLaborCost(laborCost);
                
                // Total = base fee + labor cost
                totalPrice = HARDWARE_INSTALL_BASE_FEE.add(laborCost);
                
                // No material costs for hardware install
                quote.setMaterialCosts(BigDecimal.ZERO);
                quote.setDescription("Hardware installation service including setup and testing");
                break;

            // DECOMMISSION pricing: base fee + (hourly rate * hours) + material costs
            case DECOMMISSION:
                quote.setBaseFee(DECOMMISSION_BASE_FEE);
                quote.setHourlyRate(DECOMMISSION_HOURLY_RATE);
                
                // Calculate labor cost
                BigDecimal decommLabor = DECOMMISSION_HOURLY_RATE
                    .multiply(new BigDecimal(requestDto.getEstimatedHours()));
                quote.setLaborCost(decommLabor);
                
                // Set material costs from request (e.g., disposal fees, recycling costs)
                BigDecimal materialCosts = requestDto.getMaterialCosts() != null 
                    ? requestDto.getMaterialCosts() 
                    : BigDecimal.ZERO;
                quote.setMaterialCosts(materialCosts);
                
                // Total = base fee + labor cost + material costs
                totalPrice = DECOMMISSION_BASE_FEE.add(decommLabor).add(materialCosts);
                quote.setDescription("Equipment decommissioning including removal, testing, and secure disposal");
                break;

            // EMERGENCY_ONCALL pricing: fixed monthly fee
            case EMERGENCY_ONCALL:
                quote.setBaseFee(EMERGENCY_ONCALL_MONTHLY_FEE);
                quote.setHourlyRate(BigDecimal.ZERO); // No hourly rate for fixed fee service
                quote.setLaborCost(BigDecimal.ZERO);
                quote.setMaterialCosts(BigDecimal.ZERO);
                
                // Total is just the fixed monthly fee
                totalPrice = EMERGENCY_ONCALL_MONTHLY_FEE;
                quote.setDescription("24/7 emergency on-call support service for one month");
                break;

            // Default case should never happen if service type enum is correctly used
            default:
                throw new IllegalArgumentException("Unknown service type: " + requestDto.getServiceType());
        }

        // Set estimated hours for reference in quote
        quote.setEstimatedHours(requestDto.getEstimatedHours());
        
        // Set calculated total price
        quote.setTotalPrice(totalPrice);
        
        // Return the complete quote
        return quote;
    }

    /**
     * Mark a job as completed and record completion details
     * Updates job status, calculates final price if different from quote, sends notifications
     * 
     * @param jobId the ID of the job to complete
     * @param notes technician notes about the completed work
     * @return the updated Job entity
     * @throws IllegalArgumentException if job not found
     */
    public Job completeJob(Long jobId, String notes) {
        // Step 1: Retrieve the job from database
        Optional<Job> jobOptional = jobRepository.findById(jobId);
        
        // If job doesn't exist, throw error
        if (jobOptional.isEmpty()) {
            throw new IllegalArgumentException("Job not found with ID: " + jobId);
        }

        // Step 2: Unwrap job from Optional
        Job job = jobOptional.get();

        // Step 3: Update job status and completion information
        job.setJobStatus(JobStatus.COMPLETED);
        job.setCompletionNotes(notes);
        job.setCompletedAt(LocalDateTime.now());
        
        // For now, set final price equal to quoted price
        // In a real system, this might be adjusted based on actual hours worked
        job.setFinalPrice(job.getQuotedPrice());

        // Step 4: Save updated job to database
        Job completedJob = jobRepository.save(job);

        // Step 5: Retrieve client for sending notifications
        Client client = completedJob.getClient();

        // Step 6: Send notifications to client
        emailService.sendJobReminder(completedJob, client); // Could be modified for completion email
        smsService.sendCompletionNotification(completedJob);

        // Return the updated job
        return completedJob;
    }

    /**
     * Retrieve all upcoming jobs that are scheduled or in progress
     * Used for admin dashboard to view pending work
     * Results are sorted by scheduled date (earliest first)
     * 
     * @return list of all upcoming jobs across all clients
     */
    public List<Job> getAllUpcomingJobs() {
        // Query repository for jobs with SCHEDULED or IN_PROGRESS status
        return jobRepository.findAllUpcomingJobs();
    }

    /**
     * Retrieve all jobs for a specific client
     * Shows client's complete booking history
     * 
     * @param clientId the ID of the client
     * @return list of all jobs for that client
     */
    public List<Job> getJobsByClient(Long clientId) {
        // Query repository for all jobs belonging to this client
        return jobRepository.findByClientId(clientId);
    }

    /**
     * Retrieve a specific job by ID
     * 
     * @param jobId the ID of the job to retrieve
     * @return Optional containing the job if found, or empty if not found
     */
    public Optional<Job> getJobById(Long jobId) {
        // Query repository for job by ID
        return jobRepository.findById(jobId);
    }

    /**
     * Retrieve all jobs with a specific status
     * Useful for filtering jobs by state
     * 
     * @param status the JobStatus to filter by
     * @return list of jobs with that status
     */
    public List<Job> getJobsByStatus(JobStatus status) {
        // Query repository for jobs with specific status
        return jobRepository.findByJobStatus(status);
    }

    /**
     * Update job status to IN_PROGRESS
     * Called when technician starts work on the job
     * 
     * @param jobId the ID of the job
     * @return the updated Job entity
     */
    public Job startJob(Long jobId) {
        Optional<Job> jobOptional = jobRepository.findById(jobId);
        
        if (jobOptional.isEmpty()) {
            throw new IllegalArgumentException("Job not found with ID: " + jobId);
        }

        Job job = jobOptional.get();
        // Change status from SCHEDULED to IN_PROGRESS
        job.setJobStatus(JobStatus.IN_PROGRESS);
        job.setUpdatedAt(LocalDateTime.now());
        
        return jobRepository.save(job);
    }

    /**
     * Update job status to SCHEDULED
     * Called when service is confirmed and scheduled
     * 
     * @param jobId the ID of the job
     * @return the updated Job entity
     */
    public Job scheduleJob(Long jobId) {
        Optional<Job> jobOptional = jobRepository.findById(jobId);
        
        if (jobOptional.isEmpty()) {
            throw new IllegalArgumentException("Job not found with ID: " + jobId);
        }

        Job job = jobOptional.get();
        // Change status from PENDING to SCHEDULED
        job.setJobStatus(JobStatus.SCHEDULED);
        job.setUpdatedAt(LocalDateTime.now());
        
        return jobRepository.save(job);
    }

    /**
     * Cancel a job booking
     * Can only cancel jobs that are PENDING or SCHEDULED
     * 
     * @param jobId the ID of the job to cancel
     * @return the cancelled Job entity
     */
    public Job cancelJob(Long jobId) {
        Optional<Job> jobOptional = jobRepository.findById(jobId);
        
        if (jobOptional.isEmpty()) {
            throw new IllegalArgumentException("Job not found with ID: " + jobId);
        }

        Job job = jobOptional.get();
        
        // Only allow cancellation of non-completed jobs
        if (job.getJobStatus() == JobStatus.COMPLETED) {
            throw new IllegalStateException("Cannot cancel a completed job");
        }
        
        // Change status to CANCELLED
        job.setJobStatus(JobStatus.CANCELLED);
        job.setUpdatedAt(LocalDateTime.now());
        
        return jobRepository.save(job);
    }
}
