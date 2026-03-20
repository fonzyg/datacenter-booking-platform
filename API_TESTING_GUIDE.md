# API Testing Guide

Complete guide to test all API endpoints with sample requests and responses.

## Base URL
```
http://localhost:8080/api
```

## Authentication
Currently, the API has no authentication. In production, add Spring Security JWT tokens.

---

## Endpoints Cheat Sheet

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | /jobs | Create job + quote |
| GET | /jobs/{id} | Get job details |
| GET | /jobs/client/{clientId} | Get client's jobs |
| GET | /jobs/upcoming | Get all upcoming jobs |
| GET | /jobs/status/{status} | Filter by status |
| PUT | /jobs/{id}/schedule | Mark as scheduled |
| PUT | /jobs/{id}/complete | Mark as completed |
| POST | /jobs/{id}/pay | Process payment |
| POST | /quote | Generate quote only |
| POST | /webhooks/stripe | Stripe webhooks |

---

## 1. Create Job Request

### Request
```http
POST /jobs
Content-Type: application/json

{
  "clientId": 1,
  "serviceType": "HARDWARE_INSTALL",
  "estimatedHours": 5,
  "description": "Install 10 new servers in rack A-1 to A-5 with full configuration",
  "scheduledDateTime": "2024-03-25T14:00:00",
  "materialCosts": null
}
```

### Response (201 Created)
```json
{
  "jobId": 1,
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

### What This Endpoint Does
1. ✓ Validates client exists
2. ✓ Calculates pricing based on service type
3. ✓ Creates Job record in database
4. ✓ Sends email confirmation
5. ✓ Sends SMS notification
6. ✓ Returns pricing details

---

## 2. Get Job Details

### Request
```http
GET /jobs/1
```

### Response (200 OK)
```json
{
  "id": 1,
  "client": {
    "id": 1,
    "name": "Tech Corp Inc",
    "email": "manager@techcorp.com",
    "phoneNumber": "+12025551234",
    "address": "123 Data Center Ave",
    "city": "Ashburn",
    "zipCode": "20147",
    "jobs": []
  },
  "serviceType": "HARDWARE_INSTALL",
  "jobStatus": "PENDING",
  "paymentStatus": "PENDING",
  "quotedPrice": 900.00,
  "finalPrice": null,
  "stripeChargeId": null,
  "estimatedHours": 5,
  "actualHours": null,
  "materialCosts": 0.00,
  "description": "Install 10 new servers in rack A-1 to A-5",
  "completionNotes": null,
  "createdAt": "2024-03-20T10:30:00",
  "scheduledDateTime": "2024-03-25T14:00:00",
  "completedAt": null,
  "updatedAt": "2024-03-20T10:30:00"
}
```

---

## 3. Get All Client Jobs

### Request
```http
GET /jobs/client/1
```

### Response (200 OK)
```json
[
  {
    "id": 1,
    "client": { ... },
    "serviceType": "HARDWARE_INSTALL",
    "jobStatus": "PENDING",
    ...
  },
  {
    "id": 2,
    "client": { ... },
    "serviceType": "DECOMMISSION",
    "jobStatus": "COMPLETED",
    ...
  }
]
```

---

## 4. Get Upcoming Jobs (Admin View)

### Request
```http
GET /jobs/upcoming
```

### Response (200 OK)
```json
[
  {
    "id": 1,
    "serviceType": "HARDWARE_INSTALL",
    "jobStatus": "SCHEDULED",
    "scheduledDateTime": "2024-03-22T09:00:00",
    ...
  },
  {
    "id": 3,
    "serviceType": "EMERGENCY_ONCALL",
    "jobStatus": "IN_PROGRESS",
    "scheduledDateTime": "2024-03-20T08:00:00",
    ...
  }
]
```

---

## 5. Generate Quote Only (No Booking)

### Request
```http
POST /quote
Content-Type: application/json

{
  "serviceType": "DECOMMISSION",
  "estimatedHours": 8,
  "materialCosts": 750.00
}
```

### Response (200 OK)
```json
{
  "jobId": null,
  "baseFee": 250.00,
  "laborCost": 880.00,
  "hourlyRate": 110.00,
  "estimatedHours": 8,
  "materialCosts": 750.00,
  "totalPrice": 1880.00,
  "description": "Equipment decommissioning including removal, testing, and secure disposal",
  "generatedAt": "2024-03-20T10:35:00",
  "validityDays": 30
}
```

### Pricing Breakdown
- Base Fee: $250 (service minimum)
- Labor: $110/hr × 8 hrs = $880
- Material: $750 (disposal costs)
- **Total: $1,880**

---

## 6. Schedule a Job

### Request
```http
PUT /jobs/1/schedule
```

### Response (200 OK)
```json
{
  "id": 1,
  "jobStatus": "SCHEDULED",
  "updatedAt": "2024-03-20T11:00:00",
  ...
}
```

---

## 7. Process Payment

### Request
```http
POST /jobs/1/pay
```

### Response (200 OK)
```json
{
  "chargeId": "ch_1234567890abcdef",
  "status": "processing"
}
```

### What Happens
1. ✓ Converts amount to cents ($900 → 90000)
2. ✓ Calls Stripe API with test token
3. ✓ Receives charge ID from Stripe
4. ✓ Updates Job with chargeId
5. ✓ Sets paymentStatus to PROCESSING
6. ✓ Returns charge details

**Note**: Uses test card `4242 4242 4242 4242` in development

---

## 8. Complete Job

### Request
```http
PUT /jobs/1/complete
Content-Type: application/json

{
  "notes": "Installation completed successfully. All 10 servers verified and operational. Network connectivity tested. Performance benchmarks completed."
}
```

### Response (200 OK)
```json
{
  "id": 1,
  "jobStatus": "COMPLETED",
  "paymentStatus": "PAID",
  "completionNotes": "Installation completed successfully...",
  "completedAt": "2024-03-22T16:30:00",
  "finalPrice": 900.00,
  "updatedAt": "2024-03-22T16:30:00",
  ...
}
```

### What Happens
1. ✓ Finds job by ID
2. ✓ Updates status to COMPLETED
3. ✓ Records completion timestamp
4. ✓ Stores technician notes
5. ✓ Sends completion SMS to client
6. ✓ Sends receipt email

---

## 9. Filter by Status

### Request
```http
GET /jobs/status/COMPLETED
```

### Valid Status Values
- `PENDING` - Job created, awaiting confirmation
- `SCHEDULED` - Confirmed and scheduled
- `IN_PROGRESS` - Currently being worked on
- `COMPLETED` - Finished successfully
- `CANCELLED` - Cancelled by client or system

### Response (200 OK)
```json
[
  {
    "id": 1,
    "jobStatus": "COMPLETED",
    ...
  },
  {
    "id": 5,
    "jobStatus": "COMPLETED",
    ...
  }
]
```

---

## Pricing Examples

### Example 1: Hardware Install (5 hours)
```
Service: HARDWARE_INSTALL
Hours: 5
Base Fee: $300
Hourly Rate: $120
Calculation: $300 + ($120 × 5) = $300 + $600 = $900
```

### Example 2: Decommission (6 hours + disposal)
```
Service: DECOMMISSION
Hours: 6
Material Costs: $1,200 (recycling/disposal)
Base Fee: $250
Hourly Rate: $110
Calculation: $250 + ($110 × 6) + $1,200 = $250 + $660 + $1,200 = $2,110
```

### Example 3: Emergency On-Call (Monthly)
```
Service: EMERGENCY_ONCALL
Hours: N/A (fixed monthly)
Fixed Fee: $2,000
Calculation: $2,000
```

---

## Error Responses

### 400 Bad Request - Invalid Data
```json
Response: HTTP 400
Message: "Client not found with ID: 999"
```

### 404 Not Found - Resource Doesn't Exist
```json
Response: HTTP 404
Message: (Empty body)
```

### 500 Internal Error
```json
Response: HTTP 500
Message: "Error message details..."
```

---

## Webhook Handling

Stripe sends webhooks to `/api/webhooks/stripe` when payment events occur:

### Stripe Sends (Example)
```json
{
  "type": "charge.succeeded",
  "data": {
    "object": {
      "id": "ch_1234567890",
      "amount": 90000,
      "currency": "usd",
      "metadata": {
        "job_id": "1",
        "client_email": "manager@techcorp.com"
      }
    }
  }
}
```

### Your Application
1. ✓ Receives webhook POST
2. ✓ Verifies signature
3. ✓ Extracts job_id from metadata
4. ✓ Updates paymentStatus to PAID
5. ✓ Sends receipt email
6. ✓ Returns HTTP 200

---

## Testing Workflow

### Complete User Journey

```
1. CREATE CLIENT
   - Note the client ID (e.g., id=1)

2. REQUEST QUOTE
   POST /quote
   - Get pricing breakdown

3. CREATE JOB
   POST /jobs
   - Returns jobId=1

4. SCHEDULE JOB
   PUT /jobs/1/schedule
   - Status: PENDING → SCHEDULED

5. PROCESS PAYMENT
   POST /jobs/1/pay
   - Stripe charges client
   - Status: PROCESSING → PAID (via webhook)

6. COMPLETE JOB
   PUT /jobs/1/complete
   - Add technician notes
   - Status: SCHEDULED → COMPLETED

7. RETRIEVE FINAL DETAILS
   GET /jobs/1
   - View completed job with receipt
```

---

## Database Testing

Access H2 Console during development:
```
URL: http://localhost:8080/h2-console
JDBC URL: jdbc:h2:mem:testdb
Username: sa
Password: (blank)
```

SQL queries to test:
```sql
-- View all clients
SELECT * FROM clients;

-- View all jobs
SELECT * FROM jobs;

-- View jobs by status
SELECT * FROM jobs WHERE job_status = 'COMPLETED';

-- View client's jobs
SELECT * FROM jobs WHERE client_id = 1;

-- Count paid jobs
SELECT COUNT(*) FROM jobs WHERE payment_status = 'PAID';
```

---

## Best Practices

✓ Always validate clientId exists before creating job
✓ Use ISO 8601 date format: `2024-03-25T14:00:00`
✓ Check job status before operations (e.g., can't complete PENDING job)
✓ Store chargeId locally for refunds
✓ Implement retry logic for webhook processing
✓ Log all payment transactions
✓ Use HTTPS in production
✓ Implement rate limiting (X requests/minute)
✓ Add authentication/authorization layer
✓ Validate email format before sending

---

## Load Testing Commands (Apache Bench)

```bash
# Test endpoint under load (100 requests, 10 concurrent)
ab -n 100 -c 10 http://localhost:8080/api/jobs/1

# POST request with data
ab -n 50 -c 5 -p payload.json -T application/json http://localhost:8080/api/jobs
```

---

## Performance Optimization

- Add database indexes on frequently queried columns
- Implement caching for readonly endpoints
- Use connection pooling (HikariCP)
- Enable lazy loading for related entities
- Paginate large result sets
- Set appropriate query timeouts

