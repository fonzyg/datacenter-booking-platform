package com.datacenterbooking.controller;

import com.datacenterbooking.dto.JobRequestDto;
import com.datacenterbooking.dto.QuoteDto;
import com.datacenterbooking.entity.Job;
import com.datacenterbooking.entity.JobStatus;
import com.datacenterbooking.service.JobService;
import com.datacenterbooking.service.StripeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

/**
 * JobController - REST API endpoints for job/booking management
 * Handles HTTP requests and returns JSON responses
 * All requests go through this controller which delegates to JobService for business logic
 */
@RestController
@RequestMapping("/api/jobs")
@CrossOrigin(origins = "*") // Allow requests from any origin (configure for production)
public class JobController {

    // Service layer for job business logic
    @Autowired
    private JobService jobService;

    // Service layer for payment processing
    @Autowired
    private StripeService stripeService;

    /**
     * POST /api/jobs - Create a new booking and generate quote
     * Accepts job request details, calculates price, and returns quote
     * HTTP Status 201 (Created) on success
     * 
     * @param requestDto contains clientId, serviceType, hours, description, scheduledDateTime, materialCosts
     * @return ResponseEntity with QuoteDto and HTTP status code
     */
    @PostMapping
    public ResponseEntity<QuoteDto> createJob(@RequestBody JobRequestDto requestDto) {
        try {
            // Call service layer to create job and generate quote
            QuoteDto quote = jobService.createJob(requestDto);
            
            // Return quote with HTTP 201 (Created) status
            return ResponseEntity.status(HttpStatus.CREATED).body(quote);

        } catch (IllegalArgumentException e) {
            // Return HTTP 400 (Bad Request) if validation fails
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();

        } catch (Exception e) {
            // Return HTTP 500 (Internal Server Error) for unexpected errors
            System.err.println("Error creating job: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * GET /api/jobs/{id} - Retrieve job details by ID
     * Returns full job information including client, status, pricing, and notes
     * HTTP Status 200 (OK) if found, 404 (Not Found) if not
     * 
     * @param id the job ID
     * @return ResponseEntity with Job entity and HTTP status code
     */
    @GetMapping("/{id}")
    public ResponseEntity<Job> getJobById(@PathVariable Long id) {
        try {
            // Query service layer for job by ID
            Optional<Job> job = jobService.getJobById(id);
            
            // Return job if found with HTTP 200, else HTTP 404
            return job.map(value -> ResponseEntity.ok().body(value))
                      .orElseGet(() -> ResponseEntity.notFound().build());

        } catch (Exception e) {
            // Return HTTP 500 for unexpected errors
            System.err.println("Error retrieving job: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * GET /api/jobs/client/{clientId} - Retrieve all jobs for a specific client
     * Shows complete booking history for the client
     * Returns empty list if client has no jobs
     * HTTP Status 200 (OK)
     * 
     * @param clientId the client ID to filter by
     * @return ResponseEntity with List of Job entities
     */
    @GetMapping("/client/{clientId}")
    public ResponseEntity<List<Job>> getJobsByClient(@PathVariable Long clientId) {
        try {
            // Query service layer for all jobs by client ID
            List<Job> jobs = jobService.getJobsByClient(clientId);
            
            // Return job list with HTTP 200 (OK status)
            return ResponseEntity.ok(jobs);

        } catch (Exception e) {
            // Return HTTP 500 for unexpected errors
            System.err.println("Error retrieving client jobs: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * GET /api/jobs/upcoming - Retrieve all upcoming jobs (admin view)
     * Shows all jobs that are SCHEDULED or IN_PROGRESS across all clients
     * Sorted by scheduled date (earliest first)
     * HTTP Status 200 (OK)
     * 
     * @return ResponseEntity with List of upcoming Job entities
     */
    @GetMapping("/upcoming")
    public ResponseEntity<List<Job>> getUpcomingJobs() {
        try {
            // Query service layer for all upcoming jobs
            List<Job> jobs = jobService.getAllUpcomingJobs();
            
            // Return job list with HTTP 200
            return ResponseEntity.ok(jobs);

        } catch (Exception e) {
            // Return HTTP 500 for unexpected errors
            System.err.println("Error retrieving upcoming jobs: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * PUT /api/jobs/{id}/complete - Mark a job as completed
     * Updates job status to COMPLETED and records technician notes
     * HTTP Status 200 (OK) on success, 404 if job not found
     * 
     * @param id the job ID to complete
     * @param completionNotes technician notes from request body (JSON)
     * @return ResponseEntity with updated Job entity
     */
    @PutMapping("/{id}/complete")
    public ResponseEntity<Job> completeJob(@PathVariable Long id, 
                                          @RequestBody Map<String, String> request) {
        try {
            // Extract completion notes from request body
            String notes = request.get("notes");
            
            // Call service layer to complete the job
            Job completedJob = jobService.completeJob(id, notes);
            
            // Return updated job with HTTP 200
            return ResponseEntity.ok(completedJob);

        } catch (IllegalArgumentException e) {
            // Return HTTP 404 if job not found
            return ResponseEntity.notFound().build();

        } catch (Exception e) {
            // Return HTTP 500 for unexpected errors
            System.err.println("Error completing job: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * POST /api/quote - Generate a quote without creating a job
     * Useful for clients who want to see pricing before committing
     * Returns pricing breakdown without saving to database
     * HTTP Status 200 (OK)
     * 
     * @param requestDto contains serviceType, estimatedHours, and materialCosts
     * @return ResponseEntity with QuoteDto
     */
    @PostMapping("/quote")
    public ResponseEntity<QuoteDto> generateQuote(@RequestBody JobRequestDto requestDto) {
        try {
            // Call service layer to calculate price (doesn't save to DB)
            QuoteDto quote = jobService.generateQuote(requestDto);
            
            // Return quote with HTTP 200
            return ResponseEntity.ok(quote);

        } catch (IllegalArgumentException e) {
            // Return HTTP 400 if service type is invalid
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();

        } catch (Exception e) {
            // Return HTTP 500 for unexpected errors
            System.err.println("Error generating quote: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * POST /api/jobs/{id}/pay - Process payment for a job
     * Calls Stripe service to charge the job's quoted price
     * HTTP Status 200 (OK) on success, 404 if job not found
     * 
     * @param id the job ID to pay for
     * @return ResponseEntity with success message or error
     */
    @PostMapping("/{id}/pay")
    public ResponseEntity<?> payForJob(@PathVariable Long id) {
        try {
            // Retrieve job to get amount to charge
            Optional<Job> jobOptional = jobService.getJobById(id);
            
            if (jobOptional.isEmpty()) {
                // Return HTTP 404 if job not found
                return ResponseEntity.notFound().build();
            }

            Job job = jobOptional.get();

            // Call Stripe service to process charge
            // NOTE: In production, include proper payment token from frontend
            String chargeId = stripeService.createCharge(id, job.getQuotedPrice());

            // Return success response with charge details
            return ResponseEntity.ok()
                .body("{\"chargeId\": \"" + chargeId + "\", \"status\": \"processing\"}");

        } catch (Exception e) {
            // Return HTTP 500 for payment processing errors
            System.err.println("Error processing payment: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * PUT /api/jobs/{id}/schedule - Schedule a job (change from PENDING to SCHEDULED)
     * Called when client confirms booking and picks a date
     * HTTP Status 200 (OK)
     * 
     * @param id the job ID to schedule
     * @return ResponseEntity with updated Job
     */
    @PutMapping("/{id}/schedule")
    public ResponseEntity<Job> scheduleJob(@PathVariable Long id) {
        try {
            // Call service layer to update status to SCHEDULED
            Job scheduledJob = jobService.scheduleJob(id);
            
            // Return updated job with HTTP 200
            return ResponseEntity.ok(scheduledJob);

        } catch (IllegalArgumentException e) {
            // Return HTTP 404 if job not found
            return ResponseEntity.notFound().build();

        } catch (Exception e) {
            // Return HTTP 500 for unexpected errors
            System.err.println("Error scheduling job: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * GET /api/jobs/status/{status} - Get all jobs with a specific status
     * Filter jobs by their current state (PENDING, SCHEDULED, IN_PROGRESS, etc)
     * HTTP Status 200 (OK)
     * 
     * @param status the JobStatus enum name (PENDING, SCHEDULED, COMPLETED, etc)
     * @return ResponseEntity with List of Job entities
     */
    @GetMapping("/status/{status}")
    public ResponseEntity<List<Job>> getJobsByStatus(@PathVariable String status) {
        try {
            // Convert status string to JobStatus enum
            JobStatus jobStatus = JobStatus.valueOf(status.toUpperCase());
            
            // Query service layer for jobs with this status
            List<Job> jobs = jobService.getJobsByStatus(jobStatus);
            
            // Return job list with HTTP 200
            return ResponseEntity.ok(jobs);

        } catch (IllegalArgumentException e) {
            // Return HTTP 400 if status is invalid enum value
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();

        } catch (Exception e) {
            // Return HTTP 500 for unexpected errors
            System.err.println("Error retrieving jobs by status: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}

// Import needed for Map parameter
import java.util.Map;
