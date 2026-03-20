package com.datacenterbooking.service;

import com.datacenterbooking.dto.QuoteDto;
import com.datacenterbooking.entity.Client;
import com.datacenterbooking.entity.Job;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import javax.mail.MessagingException;
import javax.mail.internet.MimeMessage;
import java.time.format.DateTimeFormatter;

/**
 * EmailService - Handles all email communications with clients
 * Sends quotes, booking confirmations, payment receipts, and reminders
 * Uses HTML emails for professional formatting
 * Extends SimpleMailMessage for easy configuration via application.yml
 */
@Service
public class EmailService {

    // Spring Mail sender injected from application context
    @Autowired
    private JavaMailSender mailSender;

    // Email sender address (from application.yml)
    private String fromEmail = "noreply@datacenterbooking.com";

    /**
     * Send booking confirmation email to client
     * Notifies client that their job has been confirmed and scheduled
     * 
     * @param job the Job entity containing booking details
     * @param client the Client entity with recipient email and name
     */
    public void sendBookingConfirmation(Job job, Client client) {
        try {
            // Create MIME message for HTML email support
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            // Step 1: Set email recipients and sender
            helper.setFrom(fromEmail);
            helper.setTo(client.getEmail());
            helper.setSubject("Booking Confirmation - Data Center Service #" + job.getId());

            // Step 2: Format date for display
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm");
            String scheduledDate = job.getScheduledDateTime() != null 
                ? job.getScheduledDateTime().format(formatter) 
                : "To be confirmed";

            // Step 3: Build HTML email body with booking details
            String htmlContent = buildBookingConfirmationHtml(job, client, scheduledDate);

            // Step 4: Set HTML content as email body
            helper.setText(htmlContent, true); // true = HTML content

            // Step 5: Send the email
            mailSender.send(message);

            System.out.println("Booking confirmation email sent to: " + client.getEmail());

        } catch (MessagingException e) {
            System.err.println("Failed to send booking confirmation email: " + e.getMessage());
        }
    }

    /**
     * Send pricing quote email to client
     * Shows price breakdown and quotes validity period
     * 
     * @param job the Job entity
     * @param client the Client entity with email
     * @param quote the QuoteDto with pricing details
     */
    public void sendQuote(Job job, Client client, QuoteDto quote) {
        try {
            // Create MIME message for HTML formatting
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            // Set email headers
            helper.setFrom(fromEmail);
            helper.setTo(client.getEmail());
            helper.setSubject("Price Quote - " + job.getServiceType().getLabel());

            // Build HTML email body with pricing breakdown
            String htmlContent = buildQuoteHtml(job, client, quote);

            // Set HTML content
            helper.setText(htmlContent, true);

            // Send email
            mailSender.send(message);

            System.out.println("Quote email sent to: " + client.getEmail());

        } catch (MessagingException e) {
            System.err.println("Failed to send quote email: " + e.getMessage());
        }
    }

    /**
     * Send payment receipt email to client
     * Confirms payment was received successfully
     * 
     * @param job the Job entity with payment and charge information
     * @param client the Client entity with email
     */
    public void sendPaymentReceipt(Job job, Client client) {
        try {
            // Create MIME message
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            // Set email headers
            helper.setFrom(fromEmail);
            helper.setTo(client.getEmail());
            helper.setSubject("Payment Receipt - Job #" + job.getId());

            // Build HTML email body with receipt details
            String htmlContent = buildPaymentReceiptHtml(job, client);

            // Set HTML content
            helper.setText(htmlContent, true);

            // Send email
            mailSender.send(message);

            System.out.println("Payment receipt email sent to: " + client.getEmail());

        } catch (MessagingException e) {
            System.err.println("Failed to send payment receipt email: " + e.getMessage());
        }
    }

    /**
     * Send job reminder email 24 hours before scheduled service
     * Reminds client of upcoming appointment
     * 
     * @param job the Job entity
     * @param client the Client entity with email
     */
    public void sendJobReminder(Job job, Client client) {
        try {
            // Create MIME message
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            // Set email headers
            helper.setFrom(fromEmail);
            helper.setTo(client.getEmail());
            helper.setSubject("Reminder: Service Appointment Tomorrow - Job #" + job.getId());

            // Format scheduled date
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm");
            String scheduledDate = job.getScheduledDateTime().format(formatter);

            // Build HTML email body with appointment reminder
            String htmlContent = buildReminderHtml(job, client, scheduledDate);

            // Set HTML content
            helper.setText(htmlContent, true);

            // Send email
            mailSender.send(message);

            System.out.println("Reminder email sent to: " + client.getEmail());

        } catch (MessagingException e) {
            System.err.println("Failed to send reminder email: " + e.getMessage());
        }
    }

    /**
     * Helper method to build HTML for booking confirmation email
     * 
     * @param job the Job entity
     * @param client the Client entity
     * @param scheduledDate formatted date string
     * @return HTML string for email body
     */
    private String buildBookingConfirmationHtml(Job job, Client client, String scheduledDate) {
        return "<html>" +
            "<body style='font-family: Arial, sans-serif;'>" +
            "<h2>Booking Confirmation</h2>" +
            "<p>Dear " + client.getName() + ",</p>" +
            "<p>Your service booking has been confirmed!</p>" +
            "<div style='border: 1px solid #ddd; padding: 20px; margin: 20px 0;'>" +
            "<p><strong>Service Type:</strong> " + job.getServiceType().getLabel() + "</p>" +
            "<p><strong>Job ID:</strong> " + job.getId() + "</p>" +
            "<p><strong>Scheduled Date:</strong> " + scheduledDate + "</p>" +
            "<p><strong>Estimated Hours:</strong> " + job.getEstimatedHours() + "</p>" +
            "<p><strong>Amount:</strong> $" + job.getQuotedPrice() + "</p>" +
            "</div>" +
            "<p>We look forward to serving you!</p>" +
            "<p>Best regards,<br>Data Center Booking Team</p>" +
            "</body>" +
            "</html>";
    }

    /**
     * Helper method to build HTML for quote email
     * 
     * @param job the Job entity
     * @param client the Client entity
     * @param quote the QuoteDto
     * @return HTML string for email body
     */
    private String buildQuoteHtml(Job job, Client client, QuoteDto quote) {
        return "<html>" +
            "<body style='font-family: Arial, sans-serif;'>" +
            "<h2>Price Quote</h2>" +
            "<p>Dear " + client.getName() + ",</p>" +
            "<p>Here is your detailed price quote:</p>" +
            "<div style='border: 1px solid #ddd; padding: 20px; margin: 20px 0;'>" +
            "<p><strong>Service:</strong> " + job.getServiceType().getLabel() + "</p>" +
            "<p><strong>Base Fee:</strong> $" + quote.getBaseFee() + "</p>" +
            "<p><strong>Labor Cost:</strong> $" + quote.getLaborCost() + " (" + 
                quote.getEstimatedHours() + " hrs × $" + quote.getHourlyRate() + "/hr)</p>" +
            (quote.getMaterialCosts() != null && quote.getMaterialCosts().compareTo(java.math.BigDecimal.ZERO) > 0 ?
                "<p><strong>Material Costs:</strong> $" + quote.getMaterialCosts() + "</p>" : "") +
            "<hr>" +
            "<p><strong style='font-size: 18px;'>TOTAL: $" + quote.getTotalPrice() + "</strong></p>" +
            "<p><small>Quote valid for " + quote.getValidityDays() + " days</small></p>" +
            "</div>" +
            "<p>Reply to confirm and schedule your service.</p>" +
            "<p>Best regards,<br>Data Center Booking Team</p>" +
            "</body>" +
            "</html>";
    }

    /**
     * Helper method to build HTML for payment receipt email
     * 
     * @param job the Job entity
     * @param client the Client entity
     * @return HTML string for email body
     */
    private String buildPaymentReceiptHtml(Job job, Client client) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM dd, yyyy");
        String paymentDate = job.getUpdatedAt().format(formatter);

        return "<html>" +
            "<body style='font-family: Arial, sans-serif;'>" +
            "<h2>Payment Receipt</h2>" +
            "<p>Dear " + client.getName() + ",</p>" +
            "<p>Thank you for your payment!</p>" +
            "<div style='border: 1px solid #ddd; padding: 20px; margin: 20px 0;'>" +
            "<p><strong>Job ID:</strong> " + job.getId() + "</p>" +
            "<p><strong>Service:</strong> " + job.getServiceType().getLabel() + "</p>" +
            "<p><strong>Amount Paid:</strong> $" + job.getQuotedPrice() + "</p>" +
            "<p><strong>Payment Date:</strong> " + paymentDate + "</p>" +
            "<p><strong>Charge ID:</strong> " + job.getStripeChargeId() + "</p>" +
            "<p><strong>Status:</strong> " + job.getPaymentStatus().getLabel() + "</p>" +
            "</div>" +
            "<p>Your service is now confirmed and will proceed as scheduled.</p>" +
            "<p>Best regards,<br>Data Center Booking Team</p>" +
            "</body>" +
            "</html>";
    }

    /**
     * Helper method to build HTML for reminder email
     * 
     * @param job the Job entity
     * @param client the Client entity
     * @param scheduledDate formatted date string
     * @return HTML string for email body
     */
    private String buildReminderHtml(Job job, Client client, String scheduledDate) {
        return "<html>" +
            "<body style='font-family: Arial, sans-serif;'>" +
            "<h2>Service Appointment Reminder</h2>" +
            "<p>Dear " + client.getName() + ",</p>" +
            "<p>This is a reminder that your service appointment is scheduled for tomorrow!</p>" +
            "<div style='border: 1px solid #ddd; padding: 20px; margin: 20px 0;'>" +
            "<p><strong>Service Type:</strong> " + job.getServiceType().getLabel() + "</p>" +
            "<p><strong>Date & Time:</strong> " + scheduledDate + "</p>" +
            "<p><strong>Location:</strong> " + client.getAddress() + ", " + client.getCity() + "</p>" +
            "</div>" +
            "<p>Please ensure someone is available at the scheduled location.</p>" +
            "<p>If you need to reschedule, please contact us as soon as possible.</p>" +
            "<p>Best regards,<br>Data Center Booking Team</p>" +
            "</body>" +
            "</html>";
    }
}
