-- =========================================================================
-- Employee Management and Payroll System - MySQL Database Schema
-- Microservices-per-database architecture (7 isolated schemas)
-- =========================================================================

-- 1. AUTH SERVICE SCHEMA
CREATE DATABASE IF NOT EXISTS ems_auth CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE ems_auth;

CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL DEFAULT 'EMPLOYEE',
    employee_id BIGINT NULL,
    department_id BIGINT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    last_login_at DATETIME NULL,
    INDEX idx_users_email (email),
    INDEX idx_users_employee_id (employee_id)
);

CREATE TABLE IF NOT EXISTS password_reset_tokens (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    token VARCHAR(120) NOT NULL UNIQUE,
    email VARCHAR(150) NOT NULL,
    expires_at DATETIME NOT NULL,
    used BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_reset_token (token)
);

CREATE TABLE IF NOT EXISTS revoked_tokens (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    token_hash VARCHAR(128) NOT NULL UNIQUE,
    revoked_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_revoked_token (token_hash)
);

-- 2. DEPARTMENT SERVICE SCHEMA
CREATE DATABASE IF NOT EXISTS ems_department CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE ems_department;

CREATE TABLE IF NOT EXISTS departments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(20) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(500),
    manager_id BIGINT NULL,
    manager_name VARCHAR(120) NULL,
    location VARCHAR(120) NULL,
    budget DECIMAL(15, 2) DEFAULT 0.00,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_dept_code (code),
    INDEX idx_dept_name (name)
);

-- 3. EMPLOYEE SERVICE SCHEMA
CREATE DATABASE IF NOT EXISTS ems_employee CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE ems_employee;

CREATE TABLE IF NOT EXISTS employees (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    employee_code VARCHAR(30) NOT NULL UNIQUE,
    first_name VARCHAR(80) NOT NULL,
    last_name VARCHAR(80),
    email VARCHAR(150) NOT NULL UNIQUE,
    phone VARCHAR(30),
    address VARCHAR(300),
    date_of_birth DATE NULL,
    gender VARCHAR(20),
    designation VARCHAR(120),
    joining_date DATE,
    employment_type VARCHAR(30) DEFAULT 'FULL_TIME',
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    department_id BIGINT NULL,
    department_name VARCHAR(100),
    manager_id BIGINT NULL,
    user_id BIGINT NULL,
    emergency_contact VARCHAR(150),
    bank_account_number VARCHAR(40),
    bank_name VARCHAR(80),
    avatar_color VARCHAR(20) DEFAULT '#1b3a63',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_emp_code (employee_code),
    INDEX idx_emp_email (email),
    INDEX idx_emp_dept (department_id)
);

CREATE TABLE IF NOT EXISTS performance_reviews (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    employee_id BIGINT NOT NULL,
    employee_name VARCHAR(150),
    employee_code VARCHAR(30),
    department_id BIGINT,
    department_name VARCHAR(100),
    reviewer_id BIGINT,
    reviewer_name VARCHAR(150),
    review_month INT,
    review_year INT NOT NULL,
    period_type VARCHAR(20) NOT NULL DEFAULT 'MONTHLY',
    rating DOUBLE NOT NULL,
    productivity_score DOUBLE,
    attendance_score DOUBLE,
    quality_score DOUBLE,
    teamwork_score DOUBLE,
    strengths VARCHAR(500),
    improvements VARCHAR(500),
    feedback VARCHAR(1000),
    status VARCHAR(20) NOT NULL DEFAULT 'PUBLISHED',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_perf_emp FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE CASCADE,
    INDEX idx_perf_emp (employee_id),
    INDEX idx_perf_dept (department_id),
    INDEX idx_perf_period (review_year, review_month)
);

-- 4. ATTENDANCE SERVICE SCHEMA
CREATE DATABASE IF NOT EXISTS ems_attendance CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE ems_attendance;

CREATE TABLE IF NOT EXISTS attendance (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    employee_id BIGINT NOT NULL,
    employee_name VARCHAR(150),
    employee_code VARCHAR(30),
    department_id BIGINT,
    attendance_date DATE NOT NULL,
    check_in_time TIME NULL,
    check_out_time TIME NULL,
    working_hours DOUBLE DEFAULT 0.0,
    status VARCHAR(20) NOT NULL,
    notes VARCHAR(300),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_att_emp_date UNIQUE (employee_id, attendance_date),
    INDEX idx_att_emp (employee_id),
    INDEX idx_att_date (attendance_date),
    INDEX idx_att_dept (department_id)
);

-- 5. LEAVE SERVICE SCHEMA
CREATE DATABASE IF NOT EXISTS ems_leave CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE ems_leave;

CREATE TABLE IF NOT EXISTS leave_balances (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    employee_id BIGINT NOT NULL,
    leave_year INT NOT NULL,
    paid_total INT DEFAULT 18,
    paid_used INT DEFAULT 0,
    sick_total INT DEFAULT 10,
    sick_used INT DEFAULT 0,
    casual_total INT DEFAULT 8,
    casual_used INT DEFAULT 0,
    unpaid_used INT DEFAULT 0,
    CONSTRAINT uk_leave_bal_emp_year UNIQUE (employee_id, leave_year)
);

CREATE TABLE IF NOT EXISTS leave_requests (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    employee_id BIGINT NOT NULL,
    employee_name VARCHAR(150),
    employee_code VARCHAR(30),
    department_id BIGINT,
    leave_type VARCHAR(25) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    total_days INT NOT NULL,
    reason VARCHAR(600) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    reviewed_by BIGINT NULL,
    reviewer_name VARCHAR(150),
    review_comment VARCHAR(500),
    reviewed_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_leave_emp (employee_id),
    INDEX idx_leave_dept (department_id),
    INDEX idx_leave_status (status)
);

-- 6. PAYROLL SERVICE SCHEMA
CREATE DATABASE IF NOT EXISTS ems_payroll CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE ems_payroll;

CREATE TABLE IF NOT EXISTS salary_structures (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    employee_id BIGINT NOT NULL UNIQUE,
    employee_code VARCHAR(30),
    employee_name VARCHAR(150),
    department_id BIGINT,
    department_name VARCHAR(100),
    designation VARCHAR(120),
    basic_salary DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    hra DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    transport_allowance DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    medical_allowance DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    special_allowance DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    bonus DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    incentive DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    provident_fund DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    professional_tax DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    income_tax DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    other_deduction DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    unpaid_leave_deduction_rate DECIMAL(5, 2) NOT NULL DEFAULT 1.00,
    effective_from DATE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_sal_emp (employee_id)
);

CREATE TABLE IF NOT EXISTS payroll_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    employee_id BIGINT NOT NULL,
    employee_code VARCHAR(30),
    employee_name VARCHAR(150),
    department_id BIGINT,
    department_name VARCHAR(100),
    designation VARCHAR(120),
    payroll_month INT NOT NULL,
    payroll_year INT NOT NULL,
    total_working_days INT DEFAULT 0,
    present_days DOUBLE DEFAULT 0.0,
    half_days DOUBLE DEFAULT 0.0,
    paid_leave_days INT DEFAULT 0,
    unpaid_leave_days INT DEFAULT 0,
    absent_days DOUBLE DEFAULT 0.0,
    payable_days DOUBLE DEFAULT 0.0,
    basic_salary DECIMAL(12, 2) DEFAULT 0.00,
    hra DECIMAL(12, 2) DEFAULT 0.00,
    transport_allowance DECIMAL(12, 2) DEFAULT 0.00,
    medical_allowance DECIMAL(12, 2) DEFAULT 0.00,
    special_allowance DECIMAL(12, 2) DEFAULT 0.00,
    total_allowances DECIMAL(12, 2) DEFAULT 0.00,
    bonuses DECIMAL(12, 2) DEFAULT 0.00,
    gross_salary DECIMAL(12, 2) DEFAULT 0.00,
    provident_fund DECIMAL(12, 2) DEFAULT 0.00,
    professional_tax DECIMAL(12, 2) DEFAULT 0.00,
    income_tax DECIMAL(12, 2) DEFAULT 0.00,
    other_deductions DECIMAL(12, 2) DEFAULT 0.00,
    unpaid_leave_deduction DECIMAL(12, 2) DEFAULT 0.00,
    absent_deduction DECIMAL(12, 2) DEFAULT 0.00,
    total_deductions DECIMAL(12, 2) DEFAULT 0.00,
    net_salary DECIMAL(12, 2) DEFAULT 0.00,
    status VARCHAR(20) NOT NULL DEFAULT 'PROCESSED',
    processed_by VARCHAR(120),
    processed_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    paid_at DATETIME NULL,
    CONSTRAINT uk_payroll_emp_month_year UNIQUE (employee_id, payroll_month, payroll_year),
    INDEX idx_payroll_period (payroll_year, payroll_month),
    INDEX idx_payroll_emp (employee_id)
);

CREATE TABLE IF NOT EXISTS payslips (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    payroll_record_id BIGINT NOT NULL UNIQUE,
    payslip_number VARCHAR(50) NOT NULL UNIQUE,
    employee_id BIGINT NOT NULL,
    employee_code VARCHAR(30),
    employee_name VARCHAR(150),
    designation VARCHAR(120),
    department_name VARCHAR(100),
    payroll_month INT NOT NULL,
    payroll_year INT NOT NULL,
    gross_salary DECIMAL(12, 2) DEFAULT 0.00,
    total_deductions DECIMAL(12, 2) DEFAULT 0.00,
    net_salary DECIMAL(12, 2) DEFAULT 0.00,
    generated_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    downloaded_count INT DEFAULT 0,
    CONSTRAINT fk_payslip_payroll FOREIGN KEY (payroll_record_id) REFERENCES payroll_records(id) ON DELETE CASCADE,
    INDEX idx_payslip_num (payslip_number),
    INDEX idx_payslip_emp (employee_id)
);

-- 7. NOTIFICATION SERVICE SCHEMA
CREATE DATABASE IF NOT EXISTS ems_notification CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE ems_notification;

CREATE TABLE IF NOT EXISTS notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    recipient_employee_id BIGINT NULL,
    recipient_email VARCHAR(150) NULL,
    recipient_role VARCHAR(20) NULL,
    type VARCHAR(40) NOT NULL,
    title VARCHAR(160) NOT NULL,
    message VARCHAR(800) NOT NULL,
    reference_id BIGINT NULL,
    reference_type VARCHAR(40) NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_notif_emp (recipient_employee_id),
    INDEX idx_notif_read (is_read)
);
