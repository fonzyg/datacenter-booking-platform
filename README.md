# Data Center Booking Platform - Spring Boot API

A comprehensive Spring Boot application for managing data center service bookings, including pricing, payment processing, email notifications, and SMS reminders.

## Quick Start

### Prerequisites
- **Java 11** or higher
- **Maven 3.6+**
- **Git**

### Installation & Running

```bash
# 1. Clone or extract the project
cd "bussiness model IT AAA services"

# 2. Install dependencies and compile
mvn clean install

# 3. Run the application
mvn spring-boot:run

# 4. Application starts on http://localhost:8080
# 5. H2 Database console: http://localhost:8080/h2-console
#    - JDBC URL: jdbc:h2:mem:testdb
#    - Username: sa
#    - Password: (leave blank)
```

## Architecture Overview

The application follows **Spring Boot best practices** with a **layered architecture**:

```
Controller Layer (REST Endpoints)
    ↓
Service Layer (Business Logic)
    ↓
Repository Layer (Database Access)
    ↓
Database (H2 in-memory for development)

External Services:
- Stripe (payment processing)
- Twilio (SMS notifications)
- Email (SMTP via application.yml)
```

## Project Structure

```
src/main/java/com/datacenterbooking/
├── DataCenterBookingApplication.java    # Main entry point
├── controller/
│   ├── JobController.java               # REST endpoints for jobs
│   └── WebhookController.java           # Stripe webhook handling
├── service/
│   ├── JobService.java                  # Job business logic
│   ├── StripeService.java               # Payment processing
│   ├── EmailService.java                # Email notifications
│   └── SmsService.java                  # SMS notifications
├── entity/
│   ├── Job.java                         # Job booking entity
│   ├── Client.java                      # Client/customer entity
│   ├── ServiceType.java                 # Service type enum
│   ├── JobStatus.java                   # Job status enum
│   └── PaymentStatus.java               # Payment status enum
├── dto/
│   ├── JobRequestDto.java               # Job creation request
│   └── QuoteDto.java                    # Pricing quote response
└── repository/
    ├── JobRepository.java               # Job database queries
    └── ClientRepository.java            # Client database queries

src/main/resources/
└── application.yml                      # Configuration

pom.xml                                  # Maven dependencies
```

---

## Service Types & Pricing Logic

### 1. **HARDWARE_INSTALL**
- **Base Fee**: $300
- **Hourly Rate**: $120/hour
- **Formula**: Base Fee + (Hourly Rate × Estimated Hours)
- **Example**: 5 hours = $300 + ($120 × 5) = $900

### 2. **DECOMMISSION**
- **Base Fee**: $250
- **Hourly Rate**: $110/hour
- **Material Costs**: Custom (disposal, recycling, etc.)
- **Formula**: Base Fee + (Hourly Rate × Estimated Hours) + Material Costs
- **Example**: 4 hours + $500 material = $250 + ($110 × 4) + $500 = $1,440

### 3. **EMERGENCY_ONCALL**
- **Fixed Monthly Fee**: $2,000
- **Formula**: Fixed $2,000 (hours not applicable)
- **No hourly calculation**

---

## REST API Endpoints

### Job Management

#### 1. **POST /api/jobs** - Create Booking + Generate Quote
```json
Request Body:
{
  "clientId": 1,
  "serviceType": "HARDWARE_INSTALL",
  "estimatedHours": 5,
  "description": "Install new servers in rack A",
  "scheduledDateTime": "2024-03-25T14:00:00",
  "materialCosts": null
}

Response (HTTP 201):
{
  "jobId": 42,
  "baseFee": 300.00,
  "laborCost": 600.00,
  "hourlyRate": 120.00,
  "estimatedHours": 5,
  "materialCosts": 0.00,
  "totalPrice": 900.00,
  "description": "Hardware installation service including setup and testing",
  "generatedAt": "2024-03-20T10:30:00",
  "validityDays": 30
}
```

#### 2. **GET /api/jobs/{id}** - Get Job Details
```
GET /api/jobs/42

Response (HTTP 200):
{
  "id": 42,
  "client": { ... },
  "serviceType": "HARDWARE_INSTALL",
  "jobStatus": "PENDING",
  "paymentStatus": "PENDING",
  "quotedPrice": 900.00,
  "finalPrice": null,
  "stripeChargeId": null,
  "estimatedHours": 5,
  "actualHours": null,
  "materialCosts": 0.00,
  "description": "Install new servers in rack A",
  "completionNotes": null,
  "createdAt": "2024-03-20T10:30:00",
  "scheduledDateTime": "2024-03-25T14:00:00",
  "completedAt": null,
  "updatedAt": "2024-03-20T10:30:00"
}
```

#### 3. **GET /api/jobs/client/{clientId}** - Get Client's Jobs
```
GET /api/jobs/client/1

Response (HTTP 200): Array of Job objects
```

#### 4. **GET /api/jobs/upcoming** - Get All Upcoming Jobs (Admin)
```
GET /api/jobs/upcoming

Response (HTTP 200): Array of SCHEDULED and IN_PROGRESS jobs (sorted by date)
```

#### 5. **PUT /api/jobs/{id}/complete** - Mark Job as Completed
```json
Request:
PUT /api/jobs/42/complete

Body:
{
  "notes": "Installation completed successfully. All systems verified and tested."
}

Response (HTTP 200): Updated Job object with status=COMPLETED
```

#### 6. **POST /api/quote** - Generate Quote Without Booking
```json
Request:
{
  "serviceType": "DECOMMISSION",
  "estimatedHours": 8,
  "materialCosts": 750.00
}

Response (HTTP 200): QuoteDto with pricing breakdown
```

#### 7. **POST /api/jobs/{id}/pay** - Process Payment
```
POST /api/jobs/42/pay

Response (HTTP 200):
{
  "chargeId": "ch_1234567890",
  "status": "processing"
}
```

#### 8. **PUT /api/jobs/{id}/schedule** - Schedule a Job
```
PUT /api/jobs/42/schedule

Response (HTTP 200): Updated Job with status=SCHEDULED
```

#### 9. **GET /api/jobs/status/{status}** - Filter Jobs by Status
```
GET /api/jobs/status/COMPLETED

Response (HTTP 200): Array of jobs with that status
Allowed statuses: PENDING, SCHEDULED, IN_PROGRESS, COMPLETED, CANCELLED
```

---

## Entity Relationships & Database Schema

### Job Entity
```java
@Entity @Table("jobs")
- id (PK)
- client_id (FK) → Client
- serviceType (ENUM)
- jobStatus (ENUM)
- paymentStatus (ENUM)
- quotedPrice (DECIMAL)
- finalPrice (DECIMAL)
- stripeChargeId (VARCHAR)
- estimatedHours (INT)
- actualHours (INT)
- materialCosts (DECIMAL)
- description (TEXT)
- completionNotes (TEXT)
- createdAt (TIMESTAMP)
- scheduledDateTime (TIMESTAMP)
- completedAt (TIMESTAMP)
- updatedAt (TIMESTAMP)
```

### Client Entity
```java
@Entity @Table("clients")
- id (PK)
- name (VARCHAR)
- email (VARCHAR) UNIQUE
- phoneNumber (VARCHAR)
- address (VARCHAR)
- city (VARCHAR)
- zipCode (VARCHAR)
- jobs (List<Job>) ← One-to-Many relationship
```

### Enums
- **ServiceType**: HARDWARE_INSTALL, DECOMMISSION, EMERGENCY_ONCALL
- **JobStatus**: PENDING, SCHEDULED, IN_PROGRESS, COMPLETED, CANCELLED
- **PaymentStatus**: PENDING, PAID, PROCESSING, FAILED, REFUNDED

---

## Configuration & Environment Variables

### application.yml

The file `src/main/resources/application.yml` contains all configuration:

```yaml
# Server
server.port: 8080

# Database (H2 in-memory)
spring.datasource.url: jdbc:h2:mem:testdb
spring.jpa.hibernate.ddl-auto: create-drop
spring.jpa.show-sql: true

# Mail (Gmail example)
spring.mail.host: smtp.gmail.com
spring.mail.port: 587
spring.mail.username: ${MAIL_USERNAME}
spring.mail.password: ${MAIL_PASSWORD}

# Stripe
stripe.secret-key: ${STRIPE_SECRET_KEY}
stripe.webhook-secret: ${STRIPE_WEBHOOK_SECRET}

# Twilio
twilio.account-sid: ${TWILIO_ACCOUNT_SID}
twilio.auth-token: ${TWILIO_AUTH_TOKEN}
twilio.phone-number: ${TWILIO_PHONE_NUMBER}
```

### Setting Environment Variables

**Linux/Mac:**
```bash
export STRIPE_SECRET_KEY="sk_test_xxxx"
export STRIPE_WEBHOOK_SECRET="whsec_xxxx"
export TWILIO_ACCOUNT_SID="ACxxxx"
export TWILIO_AUTH_TOKEN="your_token"
export TWILIO_PHONE_NUMBER="+1234567890"
export MAIL_USERNAME="your-email@gmail.com"
export MAIL_PASSWORD="your-app-password"

mvn spring-boot:run
```

**Windows PowerShell:**
```powershell
$env:STRIPE_SECRET_KEY="sk_test_xxxx"
$env:STRIPE_WEBHOOK_SECRET="whsec_xxxx"
$env:TWILIO_ACCOUNT_SID="ACxxxx"
$env:TWILIO_AUTH_TOKEN="your_token"
$env:TWILIO_PHONE_NUMBER="+1234567890"
$env:MAIL_USERNAME="your-email@gmail.com"
$env:MAIL_PASSWORD="your-app-password"

mvn spring-boot:run
```

---

## Service Layer Logic Explanation

### JobService

#### createJob() - Creating a Booking
```
1. Validate clientId exists in database
2. Call generateQuote() to calculate price
3. Create new Job entity with request data
4. Save Job to database (auto-generates ID)
5. Send confirmation email to client
6. Send SMS notification to client
7. Return QuoteDto with Job details
```

#### generateQuote() - Price Calculation
```
Switch on ServiceType:
  HARDWARE_INSTALL:
    baseFee = $300
    laborCost = $120/hr × hours
    total = baseFee + laborCost
  
  DECOMMISSION:
    baseFee = $250
    laborCost = $110/hr × hours
    total = baseFee + laborCost + materialCosts
  
  EMERGENCY_ONCALL:
    total = $2,000 (fixed monthly)
```

#### completeJob() - Marking as Done
```
1. Find job by ID, check if exists
2. Update status to COMPLETED
3. Set completedAt = now()
4. Store technician notes
5. Set finalPrice = quotedPrice (can be adjusted)
6. Save to database
7. Send notifications (email, SMS)
```

#### getAllUpcomingJobs() - Admin Dashboard
```
Query: Find all jobs where:
  - status = SCHEDULED OR status = IN_PROGRESS
Order by scheduledDateTime ASC
(Shows earliest jobs first)
```

### StripeService

#### createCharge() - Process Payment
```
1. Initialize Stripe API with secret key
2. Convert amount to cents (Stripe requirement)
3. Build charge parameters with metadata (jobId, clientEmail)
4. Call Stripe API to create charge
5. Save chargeId to Job entity
6. Update paymentStatus = PROCESSING
7. Return chargeId
```

#### handleWebhook() - Payment Confirmations
```
Stripe sends HTTP POST to /api/webhooks/stripe with event data
1. Verify webhook signature (security check)
2. Switch on event type:
   - charge.succeeded: Update paymentStatus=PAID, send receipt
   - charge.failed: Update paymentStatus=FAILED
   - charge.refunded: Update paymentStatus=REFUNDED
3. Extract jobId from charge metadata
4. Update Job object in database
5. Send appropriate notifications
```

### EmailService

Sends HTML emails using Spring Mail:
- **sendBookingConfirmation()** - After job created
- **sendQuote()** - Shows price breakdown
- **sendPaymentReceipt()** - After payment received
- **sendJobReminder()** - 24 hours before scheduled

All emails are formatted as professional HTML with:
- Company branding
- Job details
- Pricing breakdown
- Call-to-action links

### SmsService

Sends SMS notifications via Twilio:
- **sendJobReminder()** - Scheduled task runs daily
- **sendCompletionNotification()** - When job marked done
- **sendBookingConfirmationSMS()** - Quick job confirmation

---

## Dependencies Explained

### Spring Boot Starters
- **spring-boot-starter-web**: REST controllers, MVC, embedded Tomcat
- **spring-boot-starter-data-jpa**: ORM, Repository pattern, database mapping
- **spring-boot-starter-mail**: SMTP email sending
- **spring-boot-devtools**: Auto-reload during development

### Databases & Drivers
- **h2**: In-memory SQL database (perfect for dev/testing)

### Payment & Notifications
- **stripe-java**: Official Stripe API library
- **twilio**: Official Twilio SDK for SMS

### Testing
- **spring-boot-starter-test**: JUnit 5, Mockito, AssertJ

---

## Database Schema

The H2 database creates tables automatically:

```sql
CREATE TABLE clients (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(255) NOT NULL,
  email VARCHAR(255) UNIQUE,
  phone_number VARCHAR(20),
  address VARCHAR(255),
  city VARCHAR(100),
  zip_code VARCHAR(10)
);

CREATE TABLE jobs (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  client_id BIGINT NOT NULL REFERENCES clients(id),
  service_type VARCHAR(50),
  job_status VARCHAR(50),
  payment_status VARCHAR(50),
  quoted_price DECIMAL(10,2),
  final_price DECIMAL(10,2),
  stripe_charge_id VARCHAR(255),
  estimated_hours INT,
  actual_hours INT,
  material_costs DECIMAL(10,2),
  description TEXT,
  completion_notes TEXT,
  created_at TIMESTAMP NOT NULL,
  scheduled_date_time TIMESTAMP,
  completed_at TIMESTAMP,
  updated_at TIMESTAMP NOT NULL
);
```

---

## Testing the API

### Using cURL

```bash
# Create a client first (insert directly to H2)
curl -X POST http://localhost:8080/api/jobs \
  -H "Content-Type: application/json" \
  -d '{
    "clientId": 1,
    "serviceType": "HARDWARE_INSTALL",
    "estimatedHours": 5,
    "description": "Server setup",
    "scheduledDateTime": "2024-03-25T14:00:00",
    "materialCosts": null
  }'

# Get job details
curl http://localhost:8080/api/jobs/1

# Generate quote only
curl -X POST http://localhost:8080/api/quote \
  -H "Content-Type: application/json" \
  -d '{
    "serviceType": "DECOMMISSION",
    "estimatedHours": 8,
    "materialCosts": 500
  }'

# Complete a job
curl -X PUT http://localhost:8080/api/jobs/1/complete \
  -H "Content-Type: application/json" \
  -d '{"notes": "Completed successfully"}'
```

### Using Postman

1. Import the API endpoints into Postman
2. Set variables: `{{host}}=localhost:8080`
3. Create requests for each endpoint
4. Test with sample data

---

## Production Deployment Checklist

- [ ] Change database from H2 to PostgreSQL/MySQL
- [ ] Set `spring.jpa.hibernate.ddl-auto: validate` (don't auto-create schema)
- [ ] Configure real Stripe API keys (not test keys)
- [ ] Configure real Twilio credentials
- [ ] Set up proper logging framework (SLF4J with Logback)
- [ ] Enable HTTPS/SSL certificates
- [ ] Configure CORS properly (restrict origins)
- [ ] Set up database connection pooling
- [ ] Implement API rate limiting
- [ ] Add authentication/authorization (Spring Security)
- [ ] Set up monitoring and alerting
- [ ] Configure backup strategy for database

---

## Common Issues & Solutions

### Issue: H2 Console Not Accessible
**Solution**: Ensure `spring.h2.console.enabled: true` in application.yml

### Issue: Emails Not Sending
**Solution**: Set Gmail environment variables and enable "Less Secure App Access"

### Issue: Stripe Test Payment Not Working
**Solution**: Use test card `4242 4242 4242 4242` with any future expiry date

### Issue: Twilio SMS Not Sending
**Solution**: Verify phone number format is international (+1234567890)

### Issue: Compilation Errors
**Solution**: Run `mvn clean install` to rebuild all dependencies

---

## Code Quality Notes

All Java files include:
- **Comprehensive Javadoc comments** explaining class purpose
- **Inline comments** explaining business logic on each line
- **Spring annotations** for dependency injection and configuration
- **Exception handling** for robust error management
- **Transaction management** (@Transactional) for data consistency
- **Type safety** using generics and enums

---

## API Response Status Codes

- **200 OK** - Request successful
- **201 Created** - Resource created successfully
- **400 Bad Request** - Invalid input data
- **404 Not Found** - Resource doesn't exist
- **500 Internal Server Error** - Server error

---

## Support & Documentation

- **Spring Boot Docs**: https://spring.io/projects/spring-boot
- **Spring Data JPA**: https://spring.io/projects/spring-data-jpa
- **Stripe API**: https://stripe.com/docs/api
- **Twilio SDK**: https://www.twilio.com/docs/libraries/java
- **H2 Database**: http://www.h2database.com/html/main.html

---

## License

This project is provided as-is for educational and commercial use.

---

## Author Notes

This platform demonstrates:
- ✅ **Layered architecture** with clear separation of concerns
- ✅ **REST API design** following Spring Boot best practices
- ✅ **Database ORM** using Hibernate/JPA
- ✅ **Payment integration** with Stripe
- ✅ **Multi-channel notifications** (Email + SMS)
- ✅ **Configuration management** with environment variables
- ✅ **Error handling** and validation
- ✅ **Comprehensive documentation** with code comments

**Version**: 0.0.1 (Initial Development)
**Last Updated**: March 2024
