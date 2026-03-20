# SQL Sample Data - Insert into H2 Database for Testing

-- ====================================================
-- Insert Test Data into Data Center Booking Platform
-- ====================================================
-- Run these queries in H2 Console (http://localhost:8080/h2-console)
-- This creates sample data for testing the API

-- ====================================================
-- TEST CLIENTS
-- ====================================================

INSERT INTO clients (name, email, phone_number, address, city, zip_code) VALUES
('Tech Corp Inc', 'manager@techcorp.com', '+12025551234', '123 Data Center Ave', 'Ashburn', '20147'),
('Global Systems LLC', 'support@globalsys.com', '+18005552345', '456 Cloud Server Blvd', 'Herndon', '20170'),
('Enterprise Solutions', 'booking@enterprise.net', '+14155553456', '789 Hosting Lane', 'Mountain View', '94043'),
('StartUp Digital', 'ops@startupdigital.io', '+16175554567', '321 Innovation Ave', 'Boston', '02134'),
('Data Heavy Industries', 'admin@dataheavy.com', '+13125555678', '654 Storage St', 'Chicago', '60611');

-- ====================================================
-- Verify clients were inserted
-- ====================================================
-- SELECT * FROM clients;
-- Expected: 5 clients

-- ====================================================
-- TEST JOBS - PENDING
-- ====================================================

INSERT INTO jobs (
    client_id, service_type, job_status, payment_status, 
    quoted_price, final_price, stripe_charge_id,
    estimated_hours, actual_hours, material_costs,
    description, completion_notes,
    created_at, scheduled_date_time, completed_at, updated_at
) VALUES (
    1, 'HARDWARE_INSTALL', 'PENDING', 'PENDING',
    900.00, NULL, NULL,
    5, NULL, 0.00,
    'Install 10 new servers in rack A1-A10 with full configuration and testing',
    NULL,
    '2024-03-20 08:00:00', '2024-03-25 14:00:00', NULL, '2024-03-20 08:00:00'
);

-- ====================================================
-- TEST JOBS - SCHEDULED
-- ====================================================

INSERT INTO jobs (
    client_id, service_type, job_status, payment_status, 
    quoted_price, final_price, stripe_charge_id,
    estimated_hours, actual_hours, material_costs,
    description, completion_notes,
    created_at, scheduled_date_time, completed_at, updated_at
) VALUES 
(
    2, 'DECOMMISSION', 'SCHEDULED', 'PENDING',
    1440.00, NULL, NULL,
    6, NULL, 500.00,
    'Decommission and remove 20 servers, including secure data wipe and recycling',
    NULL,
    '2024-03-19 10:30:00', '2024-03-22 09:00:00', NULL, '2024-03-20 10:30:00'
),
(
    3, 'HARDWARE_INSTALL', 'SCHEDULED', 'PAID',
    700.00, 700.00, 'ch_1234567890abc',
    4, NULL, 0.00,
    'Upgrade network cards on 8 servers in rack B5',
    NULL,
    '2024-03-18 14:15:00', '2024-03-23 13:00:00', NULL, '2024-03-20 09:00:00'
);

-- ====================================================
-- TEST JOBS - IN_PROGRESS
-- ====================================================

INSERT INTO jobs (
    client_id, service_type, job_status, payment_status, 
    quoted_price, final_price, stripe_charge_id,
    estimated_hours, actual_hours, material_costs,
    description, completion_notes,
    created_at, scheduled_date_time, completed_at, updated_at
) VALUES 
(
    1, 'EMERGENCY_ONCALL', 'IN_PROGRESS', 'PAID',
    2000.00, 2000.00, 'ch_0987654321xyz',
    160, NULL, 0.00,
    'Monthly emergency on-call support service - March 2024',
    NULL,
    '2024-03-01 12:00:00', '2024-03-01 00:00:00', NULL, '2024-03-15 12:00:00'
);

-- ====================================================
-- TEST JOBS - COMPLETED
-- ====================================================

INSERT INTO jobs (
    client_id, service_type, job_status, payment_status, 
    quoted_price, final_price, stripe_charge_id,
    estimated_hours, actual_hours, material_costs,
    description, completion_notes,
    created_at, scheduled_date_time, completed_at, updated_at
) VALUES 
(
    4, 'HARDWARE_INSTALL', 'COMPLETED', 'PAID',
    900.00, 900.00, 'ch_completed_001',
    5, 5, 0.00,
    'Install SAN storage system with redundant connections',
    'Installation completed successfully. All systems verified, performance benchmarked. Client satisfied.',
    '2024-03-15 09:00:00', '2024-03-18 10:00:00', '2024-03-18 16:00:00', '2024-03-18 16:00:00'
),
(
    2, 'DECOMMISSION', 'COMPLETED', 'PAID',
    1380.00, 1380.00, 'ch_completed_002',
    7, 7, 400.00,
    'Retire 15 end-of-life servers from data center',
    'Decommission complete. All drives securely wiped per DOD standards. Recycled via certified e-waste company.',
    '2024-03-10 11:00:00', '2024-03-14 08:00:00', '2024-03-14 15:30:00', '2024-03-14 15:30:00'
),
(
    5, 'HARDWARE_INSTALL', 'COMPLETED', 'PAID',
    1020.00, 1050.00, 'ch_completed_003',
    6, 6, 50.00,
    'Install additional RAM and SSDs on database servers',
    'All upgrades completed. Database performance improved 40% in testing. Client confirmed going live tomorrow.',
    '2024-03-12 13:30:00', '2024-03-17 11:00:00', '2024-03-17 17:45:00', '2024-03-17 17:45:00'
);

-- ====================================================
-- TEST JOBS - CANCELLED
-- ====================================================

INSERT INTO jobs (
    client_id, service_type, job_status, payment_status, 
    quoted_price, final_price, stripe_charge_id,
    estimated_hours, actual_hours, material_costs,
    description, completion_notes,
    created_at, scheduled_date_time, completed_at, updated_at
) VALUES 
(
    3, 'HARDWARE_INSTALL', 'CANCELLED', 'PENDING',
    600.00, NULL, NULL,
    4, NULL, 0.00,
    'Install additional memory modules',
    'Job cancelled by client due to budget constraints.',
    '2024-03-16 09:00:00', '2024-03-27 15:00:00', NULL, '2024-03-20 11:00:00'
);

-- ====================================================
-- VERIFICATION QUERIES
-- ====================================================

-- Query 1: View all clients
-- SELECT * FROM clients;

-- Query 2: View all jobs with client names
-- SELECT j.id, c.name, j.service_type, j.job_status, j.payment_status, j.quoted_price, j.scheduled_date_time
-- FROM jobs j
-- JOIN clients c ON j.client_id = c.id
-- ORDER BY j.created_at DESC;

-- Query 3: View jobs by status
-- SELECT job_status, COUNT(*) as count
-- FROM jobs
-- GROUP BY job_status;

-- Query 4: View jobs by payment status
-- SELECT payment_status, COUNT(*) as count, SUM(quoted_price) as total_value
-- FROM jobs
-- GROUP BY payment_status;

-- Query 5: View pending jobs (need action)
-- SELECT j.id, c.name, j.service_type, j.quoted_price
-- FROM jobs j
-- JOIN clients c ON j.client_id = c.id
-- WHERE j.job_status IN ('PENDING', 'SCHEDULED')
-- ORDER BY j.scheduled_date_time ASC;

-- Query 6: View completed jobs (revenue)
-- SELECT j.id, c.name, j.service_type, j.final_price, j.completed_at
-- FROM jobs j
-- JOIN clients c ON j.client_id = c.id
-- WHERE j.job_status = 'COMPLETED'
-- ORDER BY j.completed_at DESC;

-- Query 7: Revenue summary
-- SELECT 
--     COALESCE(service_type, 'TOTAL') as service,
--     COUNT(*) as job_count,
--     SUM(final_price) as total_revenue
-- FROM jobs
-- WHERE job_status = 'COMPLETED'
-- GROUP BY service_type
-- WITH ROLLUP;

-- Query 8: Client job history
-- SELECT c.name, COUNT(j.id) as total_jobs, SUM(j.quoted_price) as total_spent
-- FROM clients c
-- LEFT JOIN jobs j ON c.id = j.client_id
-- GROUP BY c.id, c.name
-- ORDER BY total_jobs DESC;

-- ====================================================
-- AFTER RUNNING THIS SCRIPT
-- ====================================================
-- 1. Verify data: SELECT * FROM clients;
-- 2. Test API: GET http://localhost:8080/api/jobs/1
-- 3. Query jobs: GET http://localhost:8080/api/jobs/upcoming
-- 4. Create new: POST http://localhost:8080/api/jobs
