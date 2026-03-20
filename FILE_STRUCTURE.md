# Data Center Booking Platform - File Structure & What Each File Does

## Project Root Files

### pom.xml
- **Purpose**: Maven configuration and dependency management
- **Contains**: 
  - Project metadata (name, version, groupId)
  - All library dependencies (Spring Boot, Stripe, Twilio, etc.)
  - Build plugins for compilation and packaging
- **Key Dependencies**:
  - Spring Boot Web (REST API)
  - Spring Data JPA (Database ORM)
  - H2 Database (Development)
  - Stripe Java SDK (Payments)
  - Twilio SDK (SMS)
  - Spring Mail (Email)

### README.md
- **Purpose**: Complete project documentation
- **Sections**:
  - Quick start guide
  - Architecture overview
  - Service types & pricing logic
  - REST API endpoints
  - Configuration instructions
  - Database schema
  - Production deployment checklist

### API_TESTING_GUIDE.md
- **Purpose**: Detailed guide for testing all API endpoints
- **Contains**:
  - Example requests and responses for each endpoint
  - Pricing calculation examples
  - Testing workflow (complete user journey)
  - H2 database query examples
  - Performance testing commands

---

## Source Code Structure

### src/main/java/com/datacenterbooking/

#### DataCenterBookingApplication.java
- **Purpose**: Main entry point for the Spring Boot application
- **Does**:
  - Initializes Spring ApplicationContext
  - Starts embedded Tomcat server on port 8080
  - Registers all components (controllers, services, repositories)
  - Enables scheduling for periodic tasks

**Key Methods**:
```java
public static void main(String[] args) {
  // Starts the entire application
  SpringApplication.run(DataCenterBookingApplication.class, args);
}
```

---

### entity/ - Database Models

#### ServiceType.java (Enum)
- **Purpose**: Defines available service types
- **Values**: 
  - HARDWARE_INSTALL
  - DECOMMISSION
  - EMERGENCY_ONCALL
- **Usage**: Used to categorize jobs and apply pricing

#### JobStatus.java (Enum)
- **Purpose**: Tracks job lifecycle states
- **Values**:
  - PENDING (created, not confirmed)
  - SCHEDULED (confirmed, awaiting execution)
  - IN_PROGRESS (currently being worked on)
  - COMPLETED (finished)
  - CANCELLED (cancelled by client)

#### PaymentStatus.java (Enum)
- **Purpose**: Tracks payment states
- **Values**:
  - PENDING (not yet charged)
  - PAID (successfully charged)
  - PROCESSING (charge in progress)
  - FAILED (charge declined)
  - REFUNDED (money returned)

#### Client.java (Entity)
- **Purpose**: Represents a customer
- **Fields**:
  - id (PK)
  - name
  - email (unique)
  - phoneNumber
  - address
  - city
  - zipCode
  - jobs (relationship to Job)
- **Annotations**:
  - `@Entity` - database table
  - `@OneToMany` - one client has many jobs

**Database Table**: `clients`
```sql
CREATE TABLE clients (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(255),
  email VARCHAR(255) UNIQUE,
  phone_number VARCHAR(20),
  address VARCHAR(255),
  city VARCHAR(100),
  zip_code VARCHAR(10)
);
```

#### Job.java (Entity)
- **Purpose**: Core booking entity
- **Fields**:
  - id (PK)
  - client_id (FK)
  - serviceType (enum)
  - jobStatus (enum)
  - paymentStatus (enum)
  - quotedPrice / finalPrice
  - stripeChargeId
  - estimatedHours / actualHours
  - materialCosts
  - description, completionNotes
  - timestamps (createdAt, scheduledDateTime, completedAt, updatedAt)
- **Annotations**:
  - `@ManyToOne` - many jobs belong to one client
  - `@Enumerated` - store enum as string
  - `@Column` - database column configuration

**Database Table**: `jobs`
```sql
CREATE TABLE jobs (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  client_id BIGINT REFERENCES clients(id),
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
  created_at TIMESTAMP,
  scheduled_date_time TIMESTAMP,
  completed_at TIMESTAMP,
  updated_at TIMESTAMP
);
```

---

### dto/ - Data Transfer Objects

#### JobRequestDto.java
- **Purpose**: Validate and transfer incoming API requests
- **Fields**:
  - clientId
  - serviceType
  - estimatedHours
  - description
  - scheduledDateTime
  - materialCosts
- **Usage**: Received in `POST /api/jobs` requests
- **Mapping**: Converted to Job entity by service layer

#### QuoteDto.java
- **Purpose**: Return pricing information to client
- **Fields**:
  - jobId
  - baseFee
  - laborCost
  - hourlyRate
  - estimatedHours
  - materialCosts
  - totalPrice
  - description
  - generatedAt
  - validityDays
- **Usage**: Response from `POST /jobs` and `POST /quote`

---

### repository/ - Database Access Layer

#### JobRepository.java (Interface)
- **Purpose**: Data access object for Job entity
- **Extends**: `JpaRepository<Job, Long>`
- **Methods**:
  - `findByClientId(Long clientId)` - all jobs for a client
  - `findByJobStatus(JobStatus status)` - jobs by status
  - `findAllUpcomingJobs()` - SCHEDULED/IN_PROGRESS jobs (custom query)
  - `findUpcomingJobsByClientId(Long clientId)` - client's upcoming jobs
- **Technology**: Spring Data JPA (auto-implements CRUD)
- **Annotations**:
  - `@Query` - custom SQL queries

#### ClientRepository.java (Interface)
- **Purpose**: Data access object for Client entity
- **Extends**: `JpaRepository<Client, Long>`
- **Methods**:
  - `findByEmail(String email)` - lookup client by email
  - `existsByEmail(String email)` - check if email exists

---

### service/ - Business Logic Layer

#### JobService.java
- **Purpose**: Core business logic for job management
- **Key Methods**:

```java
createJob(JobRequestDto)
├─ Validate clientId exists
├─ Generate price quote
├─ Create Job entity
├─ Save to database
├─ Send email confirmation
└─ Send SMS notification

generateQuote(JobRequestDto)
├─ Switch on serviceType:
│  ├─ HARDWARE_INSTALL: baseFee + (hourly * hours)
│  ├─ DECOMMISSION: baseFee + (hourly * hours) + materials
│  └─ EMERGENCY_ONCALL: fixed $2,000
└─ Return QuoteDto

completeJob(Long jobId, String notes)
├─ Find job
├─ Update status to COMPLETED
├─ Record completion time
├─ Save technician notes
└─ Send notifications

getAllUpcomingJobs()
└─ Query jobs with SCHEDULED or IN_PROGRESS status

getJobsByClient(Long clientId)
└─ Query all jobs for specific client

getJobById(Long jobId)
└─ Find single job by ID

getJobsByStatus(JobStatus status)
└─ Find all jobs with specific status

startJob(Long jobId)
└─ Change status PENDING → IN_PROGRESS

scheduleJob(Long jobId)
└─ Change status PENDING → SCHEDULED

cancelJob(Long jobId)
└─ Change status → CANCELLED
```

**Pricing Logic Implemented**:
```
HARDWARE_INSTALL:
  Base: $300
  Hourly: $120
  Formula: 300 + (120 * hours)

DECOMMISSION:
  Base: $250
  Hourly: $110
  Formula: 250 + (110 * hours) + materials

EMERGENCY_ONCALL:
  Fixed: $2,000/month
```

**Transactions**: All methods use `@Transactional` for data consistency

#### StripeService.java
- **Purpose**: Payment processing with Stripe
- **Key Methods**:

```java
createCharge(Long jobId, BigDecimal amount)
├─ Initialize Stripe API
├─ Convert amount to cents
├─ Build charge parameters
├─ Call Stripe API
├─ Save chargeId to Job
└─ Return chargeId

handleWebhook(String payload, String sigHeader)
├─ Verify webhook signature
├─ Deserialize Stripe event
├─ Switch on event type:
│  ├─ charge.succeeded → PAID status
│  ├─ charge.failed → FAILED status
│  └─ charge.refunded → REFUNDED status
└─ Send notifications

handleChargeSucceeded(Event)
├─ Extract jobId from metadata
├─ Update paymentStatus to PAID
└─ Send receipt email

handleChargeFailed(Event)
├─ Extract jobId from metadata
└─ Update paymentStatus to FAILED

handleChargeRefunded(Event)
├─ Extract jobId from metadata
└─ Update paymentStatus to REFUNDED

refundCharge(String chargeId)
├─ Retrieve charge from Stripe
├─ Execute refund
└─ Return refund ID
```

**Stripe Flow**:
1. Client creates job → pricing quote
2. Client clicks "Pay" → `/jobs/{id}/pay` endpoint
3. Backend calls Stripe API with charge details
4. Stripe charges customer card
5. Stripe sends webhook confirmation
6. Backend receives webhook, verifies signature
7. Backend updates Job payment status

#### EmailService.java
- **Purpose**: Send HTML formatted emails
- **Key Methods**:

```java
sendBookingConfirmation(Job, Client)
└─ HTML email with booking details & status

sendQuote(Job, Client, QuoteDto)
└─ HTML email with pricing breakdown & validity

sendPaymentReceipt(Job, Client)
└─ HTML email confirming payment received

sendJobReminder(Job, Client)
└─ HTML email 24 hours before appointment
```

**Email Features**:
- HTML formatting with CSS styling
- Job details included
- Client name personalization
- Call-to-action links
- Professional branding

#### SmsService.java
- **Purpose**: Send SMS notifications via Twilio
- **Key Methods**:

```java
sendSMS(String phoneNumber, String message)
└─ Send raw SMS message via Twilio API

sendJobReminder(Job)
└─ Send appointment reminder SMS

sendCompletionNotification(Job)
└─ Send job complete notification SMS

sendBookingConfirmationSMS(Long jobId, String phone, String type)
└─ Send confirmation SMS when job created
```

**Features**:
- Uses Twilio SDK for SMS delivery
- International phone format support (+1234567890)
- Error handling without crashing

---

### controller/ - REST API Endpoints

#### JobController.java
- **Purpose**: REST endpoints for job management
- **Base Path**: `/api/jobs`
- **Endpoints**:

```
POST   /api/jobs                    Create job + quote
GET    /api/jobs/{id}               Get job details
GET    /api/jobs/client/{clientId}  Get client's jobs
GET    /api/jobs/upcoming           Get upcoming jobs
GET    /api/jobs/status/{status}    Filter by status
PUT    /api/jobs/{id}/schedule      Mark as scheduled
PUT    /api/jobs/{id}/complete      Mark as completed
POST   /api/jobs/{id}/pay           Process payment
POST   /api/quote                   Generate quote only
```

**Annotations**:
- `@RestController` - REST API controller
- `@RequestMapping` - base path
- `@PostMapping` - POST endpoint
- `@GetMapping` - GET endpoint
- `@PutMapping` - PUT endpoint
- `@PathVariable` - extract from URL
- `@RequestBody` - extract from JSON body
- `@CrossOrigin` - allow cross-origin requests

**Error Handling**:
- HTTP 201 (Created) on job creation
- HTTP 200 (OK) on success
- HTTP 404 (Not Found) if resource missing
- HTTP 400 (Bad Request) if validation fails
- HTTP 500 (Internal Error) on exceptions

#### WebhookController.java
- **Purpose**: Receive Stripe webhooks
- **Endpoint**:

```
POST /api/webhooks/stripe
```

**Function**:
1. Receives Stripe event POST
2. Passes to StripeService for processing
3. Returns HTTP 200 to acknowledge

---

### src/main/resources/

#### application.yml
- **Purpose**: Application configuration
- **Sections**:

```yaml
server:
  port: 8080  # Server port

spring:
  jpa:
    hibernate:
      ddl-auto: create-drop  # Auto-create schema
    show-sql: true  # Log all SQL

  datasource:
    url: jdbc:h2:mem:testdb  # H2 in-memory DB
    username: sa
    password: (blank)

  h2:
    console:
      enabled: true  # Access at /h2-console

  mail:
    host: smtp.gmail.com
    username: ${MAIL_USERNAME}  # From environment
    password: ${MAIL_PASSWORD}

stripe:
  secret-key: ${STRIPE_SECRET_KEY}
  webhook-secret: ${STRIPE_WEBHOOK_SECRET}

twilio:
  account-sid: ${TWILIO_ACCOUNT_SID}
  auth-token: ${TWILIO_AUTH_TOKEN}
  phone-number: ${TWILIO_PHONE_NUMBER}
```

**Configuration**:
- Environment variables for sensitive data
- H2 database for development
- Email via SMTP (Gmail example)
- Stripe & Twilio credentials

---

## How These Files Work Together

### Request Flow Example: Create Job

```
1. Client sends POST /api/jobs with JobRequestDto
   ↓
2. JobController.createJob() receives request
   ↓
3. Validates @RequestBody using JobRequestDto annotations
   ↓
4. Calls jobService.createJob(requestDto)
   ↓
5. JobService:
   - Finds Client by clientId using ClientRepository
   - Calls generateQuote() to calculate price
   - Creates Job entity with data
   - Calls jobRepository.save(job) → Database INSERT
   - Calls emailService.sendQuote() → SMTP → Client email
   - Calls smsService.sendSMS() → Twilio API → Client SMS
   ↓
6. Returns QuoteDto with HTTP 201 status
   ↓
7. Client receives JSON response with pricing
```

### Payment Flow: Process Charge

```
1. Client sends POST /api/jobs/{id}/pay
   ↓
2. JobController retrieves Job from database
   ↓
3. Calls stripeService.createCharge(jobId, amount)
   ↓
4. StripeService:
   - Initializes Stripe with API key from application.yml
   - Converts amount to cents ($900 → 90000)
   - Calls Stripe API with charge parameters
   - Stripe returns chargeId
   - Saves chargeId to Job in database
   ↓
5. Returns chargeId with HTTP 200
   ↓
6. Sometime later, Stripe sends webhook to /api/webhooks/stripe
   ↓
7. WebhookController.handleStripeWebhook() called
   ↓
8. StripeService.handleWebhook():
   - Verifies webhook signature (security)
   - Deserializes Stripe event data
   - Extracts jobId from charge metadata
   - Updates Job paymentStatus to PAID
   - Calls emailService.sendPaymentReceipt()
   ↓
9. Webhook processing complete
```

---

## File Dependencies

```
DataCenterBookingApplication
├─ JobController
│  ├─ JobService
│  │  ├─ JobRepository
│  │  ├─ ClientRepository
│  │  ├─ EmailService
│  │  └─ SmsService
│  └─ StripeService
│     ├─ JobRepository
│     └─ EmailService
└─ WebhookController
   └─ StripeService
```

---

## Database Tables Created

```sql
CLIENTS table (from Client.java):
- id (PK)
- name
- email
- phone_number
- address
- city
- zip_code

JOBS table (from Job.java):
- id (PK)
- client_id (FK)
- service_type
- job_status
- payment_status
- quoted_price
- final_price
- stripe_charge_id
- estimated_hours
- actual_hours
- material_costs
- description
- completion_notes
- created_at
- scheduled_date_time
- completed_at
- updated_at
```

---

## Compilation & Execution

```bash
# 1. Compile all files
mvn clean install
  └─ Uses pom.xml to download dependencies
  └─ Compiles all Java files
  └─ Runs tests
  └─ Creates target/databooking-platform-0.0.1.jar

# 2. Run application
mvn spring-boot:run
  └─ Starts DataCenterBookingApplication.main()
  └─ Initializes database
  └─ Starts Tomcat on port 8080
  └─ Registers all REST endpoints

# 3. Access API
http://localhost:8080/api/jobs
http://localhost:8080/h2-console
```

---

## Key Design Patterns Used

1. **MVC Pattern**: Model (Entity) → View (DTO) → Controller
2. **Layered Architecture**: Controller → Service → Repository → Database
3. **Dependency Injection**: @Autowired fields injected by Spring
4. **Repository Pattern**: Abstracts database queries
5. **Enum Pattern**: Type-safe constants for ServiceType, JobStatus, PaymentStatus
6. **DTO Pattern**: Separate request/response objects from database entities
7. **Exception Handling**: Try-catch with appropriate HTTP status codes

---

## Summary Statistics

- **Total Files**: 18
- **Java Classes**: 13
- **Configuration Files**: 2 (pom.xml, application.yml)
- **Documentation**: 2 (README.md, API_TESTING_GUIDE.md)
- **Lines of Code**: ~3,000
- **Comments**: ~50% of code

---

