package com.datacenterbooking.service;

import com.datacenterbooking.entity.Job;
import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * SmsService - Handles SMS/text message notifications via Twilio
 * Sends quick notifications to clients about jobs and reminders
 * Twilio credentials are injected from application.yml for security
 */
@Service
public class SmsService {

    // Twilio account SID (unique account identifier)
    @Value("${twilio.account-sid}")
    private String accountSid;

    // Twilio auth token (like password, kept secret)
    @Value("${twilio.auth-token}")
    private String authToken;

    // Twilio phone number (the "from" number for SMS)
    @Value("${twilio.phone-number}")
    private String twilioPhoneNumber;

    /**
     * Send SMS message to a phone number
     * Low-level method used by higher-level notification methods
     * 
     * @param phoneNumber the recipient's phone number (international format: +1234567890)
     * @param message the text message to send (max 160 characters recommended)
     */
    public void sendSMS(String phoneNumber, String message) {
        try {
            // Initialize Twilio with account credentials
            Twilio.init(accountSid, authToken);

            // Create and send the SMS message
            // Message object handles all Twilio API communication
            Message smsMessage = Message.creator(
                new PhoneNumber(phoneNumber), // To number (recipient)
                new PhoneNumber(twilioPhoneNumber), // From number (our Twilio number)
                message // Message body
            ).create(); // Send the message

            // Log successful send
            System.out.println("SMS sent successfully. SID: " + smsMessage.getSid());

        } catch (Exception e) {
            // Log error but don't crash - SMS is non-critical
            System.err.println("Failed to send SMS to " + phoneNumber + ": " + e.getMessage());
        }
    }

    /**
     * Send job reminder SMS 24 hours before scheduled service
     * Brief reminder to client about upcoming appointment
     * 
     * @param job the Job entity with scheduling and service details
     */
    public void sendJobReminder(Job job) {
        try {
            // Construct reminder message with key job details
            String message = "Reminder: Your " + job.getServiceType().getLabel() + 
                " service (Job #" + job.getId() + ") is scheduled for tomorrow. " +
                "Reply CONFIRM to acknowledge.";

            // Get client phone number from related client entity
            String phoneNumber = job.getClient().getPhoneNumber();

            // Send the SMS
            sendSMS(phoneNumber, message);

        } catch (Exception e) {
            System.err.println("Failed to send job reminder SMS: " + e.getMessage());
        }
    }

    /**
     * Send job completion notification SMS
     * Notifies client that their service work is done
     * 
     * @param job the completed Job entity
     */
    public void sendCompletionNotification(Job job) {
        try {
            // Construct completion message with job ID and status
            String message = "Job #" + job.getId() + " has been completed. " +
                "Thank you for using our service. Invoice details have been emailed to you.";

            // Get client phone number
            String phoneNumber = job.getClient().getPhoneNumber();

            // Send the SMS
            sendSMS(phoneNumber, message);

        } catch (Exception e) {
            System.err.println("Failed to send completion notification SMS: " + e.getMessage());
        }
    }

    /**
     * Send booking confirmation SMS
     * Notifies client that a new job has been created and quoted
     * 
     * @param jobId the ID of the newly created job
     * @param clientPhoneNumber the client's phone number
     * @param serviceType the type of service booked
     */
    public void sendBookingConfirmationSMS(Long jobId, String clientPhoneNumber, String serviceType) {
        try {
            // Construct confirmation message
            String message = "Booking confirmed! Job #" + jobId + " - " + serviceType + 
                ". Check your email for quote and payment details.";

            // Send the SMS
            sendSMS(clientPhoneNumber, message);

        } catch (Exception e) {
            System.err.println("Failed to send booking confirmation SMS: " + e.getMessage());
        }
    }
}
