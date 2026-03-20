package com.datacenterbooking;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * DataCenterBookingApplication - Main entry point for Spring Boot application
 * This class bootstraps the entire application context and starts the embedded Tomcat server
 * @SpringBootApplication enables auto-configuration, component scanning, and bean definitions
 * @EnableScheduling activates scheduled job execution (e.g., for sending reminders)
 */
@SpringBootApplication
@EnableScheduling // Enable @Scheduled annotation support for periodic tasks
@ComponentScan(basePackages = "com.datacenterbooking") // Scan for components in our package
public class DataCenterBookingApplication {

    /**
     * Main method - Entry point for application execution
     * Spring Boot will automatically:
     * 1. Create ApplicationContext with all beans
     * 2. Configure database connections
     * 3. Initialize repositories and services
     * 4. Start embedded Tomcat server on port 8080
     * 5. Register REST endpoints
     * 
     * @param args command line arguments (not used in this application)
     */
    public static void main(String[] args) {
        // Start the Spring Boot application
        SpringApplication.run(DataCenterBookingApplication.class, args);
        
        System.out.println("===========================================");
        System.out.println("Data Center Booking Platform Started");
        System.out.println("Server running on: http://localhost:8080");
        System.out.println("===========================================");
    }
}
