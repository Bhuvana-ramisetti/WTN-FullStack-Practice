-- =========================================================================
-- Wipro Limited - Employee Management and Payroll System Sample Seed Data
-- Note: Every microservice also includes an automatic DataInitializer that
-- populates these records on first boot if the database tables are empty.
-- Default Passwords (BCrypt encoded by AuthService DataInitializer):
--   Admin   : admin@company.com       / Admin@123
--   Manager : manager.eng@company.com / Manager@123
--   Manager : manager.hr@company.com  / Manager@123
--   Employee: john.doe@company.com    / Employee@123
--   Employee: priya.sharma@company.com/ Employee@123
--   Employee: alex.chen@company.com   / Employee@123
--   Employee: sara.khan@company.com   / Employee@123
-- =========================================================================

USE ems_department;
INSERT IGNORE INTO departments (id, code, name, description, manager_id, manager_name, location, budget, active) VALUES
(1, 'SE', 'Software Engineering', 'Full-stack product engineering, microservices, and enterprise application delivery.', 2, 'Marcus Vance', 'Bengaluru - Electronic City T4', 18500000.00, TRUE),
(2, 'HR', 'Human Resources', 'Talent acquisition, employee relations, learning, and people operations.', 3, 'Elena Rostova', 'Bengaluru - Sarjapur Campus T2', 6200000.00, TRUE),
(3, 'FIN', 'Finance and Accounts', 'Corporate accounting, payroll processing, taxation, and compliance.', NULL, NULL, 'Bengaluru - Sarjapur Campus T1', 5400000.00, TRUE),
(4, 'IT', 'Information Technology', 'Internal IT infrastructure, service desk, networking, and endpoint management.', NULL, NULL, 'Hyderabad - Gachibowli Campus', 9800000.00, TRUE),
(5, 'CLD', 'Cloud Computing', 'AWS, Azure, GCP migrations, Kubernetes platforms, and SRE operations.', NULL, NULL, 'Pune - Hinjewadi Phase 2', 14200000.00, TRUE),
(6, 'SEC', 'Cybersecurity', 'SOC operations, IAM governance, VAPT audits, and zero-trust security.', NULL, NULL, 'Chennai - Sholinganallur SEZ', 8900000.00, TRUE),
(7, 'DA', 'Data Analytics', 'BI reporting, data engineering, ETL pipelines, and AI/ML solutions.', NULL, NULL, 'Hyderabad - Madhapur Campus', 11600000.00, TRUE),
(8, 'QA', 'Quality Assurance', 'Automated testing, performance benchmarking, and release quality gates.', NULL, NULL, 'Noida - Sector 126 Campus', 7400000.00, TRUE),
(9, 'PMO', 'Project Management', 'Agile delivery governance, client engagements, and program management.', NULL, NULL, 'Bengaluru - Sarjapur Campus T3', 8100000.00, TRUE);

USE ems_employee;
INSERT IGNORE INTO employees (id, employee_code, first_name, last_name, email, phone, address, designation, joining_date, employment_type, status, department_id, department_name, manager_id, user_id, avatar_color, bank_name, bank_account_number) VALUES
(1, 'WIP-1001', 'System', 'Administrator', 'admin@company.com', '+91-80-4001-1001', 'Doddakannelli, Sarjapur Road, Bengaluru', 'HR Executive', '2020-01-15', 'FULL_TIME', 'ACTIVE', 2, 'Human Resources', NULL, 1, '#1e1b4b', 'HDFC Bank', '501001001001'),
(2, 'WIP-1002', 'Marcus', 'Vance', 'manager.eng@company.com', '+91-80-4001-1002', 'Electronic City Phase 1, Bengaluru', 'Project Manager', '2021-03-10', 'FULL_TIME', 'ACTIVE', 1, 'Software Engineering', 1, 2, '#4f46e5', 'ICICI Bank', '501001001002'),
(3, 'WIP-1003', 'Elena', 'Rostova', 'manager.hr@company.com', '+91-80-4001-1003', 'Koramangala 4th Block, Bengaluru', 'HR Executive', '2021-06-01', 'FULL_TIME', 'ACTIVE', 2, 'Human Resources', 1, 3, '#6d28d9', 'ICICI Bank', '501001001003'),
(4, 'WIP-1004', 'John', 'Doe', 'john.doe@company.com', '+91-40-4001-1004', 'Gachibowli IT Corridor, Hyderabad', 'Senior Software Engineer', '2022-04-18', 'FULL_TIME', 'ACTIVE', 1, 'Software Engineering', 2, 4, '#2563eb', 'SBI', '501001001004'),
(5, 'WIP-1005', 'Priya', 'Sharma', 'priya.sharma@company.com', '+91-20-4001-1005', 'Hinjewadi Phase 2, Pune', 'Cloud Engineer', '2023-02-01', 'FULL_TIME', 'ACTIVE', 5, 'Cloud Computing', 2, 5, '#7c3aed', 'Axis Bank', '501001001005'),
(6, 'WIP-1006', 'Alex', 'Chen', 'alex.chen@company.com', '+91-44-4001-1006', 'Sholinganallur OMR, Chennai', 'Data Analyst', '2022-09-12', 'FULL_TIME', 'ACTIVE', 7, 'Data Analytics', 1, 6, '#0284c7', 'HDFC Bank', '501001001006'),
(7, 'WIP-1007', 'Sara', 'Khan', 'sara.khan@company.com', '+91-120-4001-1007', 'Sector 126 Expressway, Noida', 'QA Engineer', '2024-01-08', 'FULL_TIME', 'ACTIVE', 8, 'Quality Assurance', 1, 7, '#5b21b6', 'Axis Bank', '501001001007');

USE ems_payroll;
INSERT IGNORE INTO salary_structures (id, employee_id, employee_code, employee_name, department_id, department_name, designation, basic_salary, hra, transport_allowance, medical_allowance, special_allowance, bonus, incentive, provident_fund, professional_tax, income_tax, other_deduction, unpaid_leave_deduction_rate, active) VALUES
(1, 1, 'WIP-1001', 'System Administrator', 2, 'Human Resources', 'HR Executive', 85000.00, 34000.00, 5000.00, 4000.00, 12000.00, 10000.00, 5000.00, 10200.00, 200.00, 14500.00, 500.00, 1.00, TRUE),
(2, 2, 'WIP-1002', 'Marcus Vance', 1, 'Software Engineering', 'Project Manager', 78000.00, 31200.00, 4500.00, 3500.00, 9500.00, 8000.00, 4000.00, 9360.00, 200.00, 12500.00, 0.00, 1.00, TRUE),
(3, 3, 'WIP-1003', 'Elena Rostova', 2, 'Human Resources', 'HR Executive', 65000.00, 26000.00, 4000.00, 3000.00, 7000.00, 5000.00, 3000.00, 7800.00, 200.00, 9200.00, 0.00, 1.00, TRUE),
(4, 4, 'WIP-1004', 'John Doe', 1, 'Software Engineering', 'Senior Software Engineer', 60000.00, 24000.00, 3500.00, 3000.00, 6500.00, 5000.00, 2500.00, 7200.00, 200.00, 8500.00, 0.00, 1.00, TRUE),
(5, 5, 'WIP-1005', 'Priya Sharma', 5, 'Cloud Computing', 'Cloud Engineer', 52000.00, 20800.00, 3000.00, 2500.00, 5000.00, 4000.00, 2000.00, 6240.00, 200.00, 6500.00, 0.00, 1.00, TRUE),
(6, 6, 'WIP-1006', 'Alex Chen', 7, 'Data Analytics', 'Data Analyst', 48000.00, 19200.00, 3000.00, 2500.00, 4500.00, 3500.00, 1500.00, 5760.00, 200.00, 5500.00, 0.00, 1.00, TRUE),
(7, 7, 'WIP-1007', 'Sara Khan', 8, 'Quality Assurance', 'QA Engineer', 44000.00, 17600.00, 3000.00, 2000.00, 4000.00, 3000.00, 1500.00, 5280.00, 200.00, 4800.00, 0.00, 1.00, TRUE);

USE ems_leave;
INSERT IGNORE INTO leave_balances (id, employee_id, leave_year, paid_total, paid_used, sick_total, sick_used, casual_total, casual_used, unpaid_used) VALUES
(1, 1, 2026, 18, 0, 10, 0, 8, 0, 0),
(2, 2, 2026, 18, 0, 10, 0, 8, 0, 0),
(3, 3, 2026, 18, 0, 10, 0, 8, 0, 0),
(4, 4, 2026, 18, 2, 10, 0, 8, 0, 0),
(5, 5, 2026, 18, 0, 10, 2, 8, 0, 0),
(6, 6, 2026, 18, 0, 10, 0, 8, 0, 0),
(7, 7, 2026, 18, 0, 10, 0, 8, 1, 1);

USE ems_notification;
INSERT IGNORE INTO notifications (id, recipient_employee_id, recipient_email, recipient_role, type, title, message, is_read) VALUES
(1, NULL, NULL, 'ALL', 'ANNOUNCEMENT', 'Welcome to Wipro Limited EMS Payroll Portal', 'Please check in daily and submit leave requests at least 3 days in advance.', FALSE),
(2, 4, 'john.doe@company.com', 'EMPLOYEE', 'PAYSLIP_READY', 'Payslip Ready', 'Your monthly payslip is ready for PDF download in Payslip History.', FALSE),
(3, 2, 'manager.eng@company.com', 'MANAGER', 'LEAVE_APPLIED', 'Pending Leave Request', 'John Doe has submitted a leave application awaiting your approval.', FALSE);
