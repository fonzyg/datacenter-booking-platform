# Getting Started - Step by Step

Follow these steps to compile and run the Data Center Booking Platform.

## Prerequisites Check

Before starting, verify you have:

```bash
# Check Java version (must be 11 or higher)
java -version
# Output should show: openjdk 11 or later

# Check Maven version (must be 3.6+)
mvn -version
# Output should show: Apache Maven 3.6.x or later
```

If either is missing, download and install:
- **Java 11**: https://openjdk.java.net/projects/jdk/11/
- **Maven**: https://maven.apache.org/download.cgi

---

## Step 1: Navigate to Project Directory

```powershell
# Windows PowerShell
cd "C:\Users\fonz\Desktop\bussiness model IT AAA services"

# Verify you're in the right directory
ls
# You should see: pom.xml, src/, README.md, etc.
```

---

## Step 2: Clean and Build the Project

```bash
# Download all dependencies and compile code
mvn clean install

# This command:
# 1. Removes old build artifacts (clean)
# 2. Downloads all dependencies from Maven Central
# 3. Compiles all Java source code (.java → .class)
# 4. Runs unit tests
# 5. Packages into JAR file
# 6. Creates target/ directory with compiled code

# Expected output:
# [INFO] Scanning for projects...
# [INFO] Building Data Center Booking Platform...
# [INFO] Downloading dependencies...
# [INFO] Compilation successful
# [INFO] BUILD SUCCESS
```

**First time warning**: First build takes longer (downloading dependencies). Subsequent builds are faster.

---

## Step 3: Run the Application

```bash
# Option 1: Using Maven Spring Boot Plugin (recommended)
mvn spring-boot:run

# Option 2: Using compiled JAR
java -jar target/databooking-platform-0.0.1.jar

# Expected output:
# [INFO] Starting DataCenterBookingApplication...
# [INFO] Tomcat started on port(s): 8080
# [INFO] Started DataCenterBookingApplication in X.XXX seconds
# ==========================================
# Data Center Booking Platform Started
# Server running on: http://localhost:8080
# ==========================================
```

---

## Step 4: Verify the Application is Running

### Option A: Open in Browser
```
Navigate to: http://localhost:8080
Response: Whitelabel Error Page (this is normal - no root endpoint defined)
```

### Option B: Test with curl
```powershell
# Test an endpoint
curl http://localhost:8080/api/jobs/1
# Returns: 404 (no jobs yet, which is correct)
```

### Option C: Access H2 Database Console
```
Navigate to: http://localhost:8080/h2-console

Login with:
- JDBC URL: jdbc:h2:mem:testdb
- Username: sa
- Password: (leave blank)
- Click "Connect"

You'll see empty JOBS and CLIENTS tables
```

---

## Step 5: Test API Endpoints

### Add a Client to the Database

Open H2 Console (step 4, option C) and run:

```sql
INSERT INTO clients (name, email, phone_number, address, city, zip_code) 
VALUES (
  'Tech Corp Inc',
  'manager@techcorp.com',
  '+12025551234',
  '123 Data Center Ave',
  'Ashburn',
  '20147'
);
```

Click "Run" or press Ctrl+Enter.

Query to verify:
```sql
SELECT * FROM clients;
```

### Create a Job via API

Open PowerShell or use curl:

```powershell
$body = @{
    clientId = 1
    serviceType = "HARDWARE_INSTALL"
    estimatedHours = 5
    description = "Install 10 new servers"
    scheduledDateTime = "2024-03-25T14:00:00"
    materialCosts = $null
} | ConvertTo-Json

curl -Method POST `
  -Uri http://localhost:8080/api/jobs `
  -Headers @{"Content-Type"="application/json"} `
  -Body $body
```

Expected response:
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
  "generatedAt": "2024-03-20T11:00:00",
  "validityDays": 30
}
```

### Verify Job Created in Database

In H2 Console:
```sql
SELECT * FROM jobs;
```

You should see the job you just created.

---

## Step 6: Stop the Application

```powershell
# Press Ctrl+C in the terminal where Maven is running
# Or in Windows Task Manager:
# - Find java.exe process
# - Right-click → End Task
```

---

## Configuration for External Services

### Option 1: Test Without Email/SMS/Stripe

The application works fine without configuring these services:

- **Email**: Errors logged to console, application continues
- **SMS**: Errors logged to console, application continues
- **Stripe**: Only needed for `/api/jobs/{id}/pay` endpoint

### Option 2: Configure Email (Gmail)

Set environment variables:

```powershell
# Enable Gmail app password first:
# 1. Go to https://myaccount.google.com/app-passwords
# 2. Select Mail and Windows Computer
# 3. Copy the 16-character password

$env:MAIL_USERNAME="your-email@gmail.com"
$env:MAIL_PASSWORD="xxxx xxxx xxxx xxxx"

mvn spring-boot:run
```

### Option 3: Configure Stripe

Sign up at https://stripe.com/docs/development/quickstart

```powershell
$env:STRIPE_SECRET_KEY="sk_test_xxxxx"
$env:STRIPE_WEBHOOK_SECRET="whsec_xxxxx"

mvn spring-boot:run
```

### Option 4: Configure Twilio

Sign up at https://www.twilio.com/console/sms/getting-started

```powershell
$env:TWILIO_ACCOUNT_SID="ACxxxxx"
$env:TWILIO_AUTH_TOKEN="your_token_here"
$env:TWILIO_PHONE_NUMBER="+1234567890"

mvn spring-boot:run
```

---

## Troubleshooting

### Problem: "Port 8080 already in use"

```powershell
# Find what's using port 8080
netstat -ano | findstr :8080

# Kill the process (replace PID with the number)
taskkill /PID 1234 /F

# Or use different port:
mvn spring-boot:run -Dspring-boot.run.arguments="--server.port=8081"
```

### Problem: "Maven command not found"

```powershell
# Add Maven to PATH:
# 1. Find Maven installation (e.g., C:\Program Files\apache-maven-3.8.1)
# 2. Add to Environment Variables
# 3. Restart PowerShell

# Or use full path:
"C:\Program Files\apache-maven-3.8.1\bin\mvn" clean install
```

### Problem: "Java compilation errors"

```powershell
# Force rebuild:
mvn clean install -DskipTests

# Check Java version:
java -version  # Must be 11+

# Update Maven:
mvn -v
```

### Problem: "H2 console won't connect"

```powershell
# Verify application is running:
curl http://localhost:8080/api/jobs/1

# Try URL: http://localhost:8080/h2-console
# Check JDBC URL: jdbc:h2:mem:testdb (must match application.yml)
```

### Problem: "Emails not sending"

```powershell
# Check Gmail app password settings:
# Go to https://myaccount.google.com/app-passwords

# Enable less secure apps:
# https://myaccount.google.com/lesssecureapps

# Check logs for error messages:
# Look for "Failed to send" in console output
```

---

## Common Commands Reference

```powershell
# Build and run
mvn clean install
mvn spring-boot:run

# Build only (no run)
mvn clean package

# Run tests
mvn test

# Skip tests during build
mvn clean install -DskipTests

# Run specific test
mvn -Dtest=TestClassName test

# See dependency tree
mvn dependency:tree

# Update dependencies
mvn versions:display-dependency-updates

# Create executable JAR
mvn clean package -DskipTests
java -jar target/databooking-platform-0.0.1.jar

# View Spring Boot logs in JSON format
mvn spring-boot:run > app.log 2>&1

# Run on different port
mvn spring-boot:run -Dspring-boot.run.arguments="--server.port=8081"
```

---

## Verification Checklist

- [ ] Java 11+ installed (`java -version`)
- [ ] Maven 3.6+ installed (`mvn -version`)
- [ ] In correct directory (see `pom.xml`)
- [ ] Built successfully (`mvn clean install`)
- [ ] Application starts (`mvn spring-boot:run`)
- [ ] Server listens on port 8080
- [ ] H2 console accessible (http://localhost:8080/h2-console)
- [ ] Can view CLIENTS and JOBS tables
- [ ] API responds (http://localhost:8080/api/jobs)
- [ ] Logs show "BUILD SUCCESS"

---

## Next Steps

1. **Add Test Data**: Insert clients in H2 console
2. **Test Endpoints**: Use curl or Postman (see API_TESTING_GUIDE.md)
3. **Review Code**: Read inline comments in each Java file
4. **Configure Services**: Add Stripe, Twilio, Email as needed
5. **Deploy**: Follow production checklist in README.md

---

## Support Resources

- **Spring Boot**: https://spring.io/projects/spring-boot
- **Maven**: https://maven.apache.org/
- **Java 11**: https://openjdk.java.net/projects/jdk/11/
- **H2 Database**: http://www.h2database.com/
- **Project Docs**: See README.md, FILE_STRUCTURE.md

---

**You're all set! The application should now be running on http://localhost:8080** ✓

