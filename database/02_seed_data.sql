-- ============================================================================
-- Seed Data for Student Management System (studentdb)
-- Note: Default password for demo users below is 'Password@123' (BCrypt hash)
-- ============================================================================

USE studentdb;

-- Departments
INSERT IGNORE INTO departments (code, name, head_of_department, description) VALUES
('CSE', 'Computer Science', 'Dr. Arvind Krishnan', 'Department of Computer Science and Engineering covering AI, Cloud, and Full-Stack Systems.'),
('ECE', 'Electronics & Communication', 'Dr. Meera Nair', 'Department of Electronics, Embedded Systems, and VLSI Design.'),
('IT', 'Information Technology', 'Dr. Rajeshwar Rao', 'Department of Information Technology, Cybersecurity, and Data Analytics.'),
('MECH', 'Mechanical Engineering', 'Dr. Suresh Kulkarni', 'Department of Mechanical Engineering, Robotics, and CAD/CAM.'),
('EEE', 'Electrical Engineering', 'Dr. Kavitha Subramanian', 'Department of Electrical and Power Systems Engineering.');

-- Users (BCrypt hash of 'Password@123')
INSERT IGNORE INTO users (username, email, password, full_name, role, department, active) VALUES
('admin', 'admin@kluniversity.in', '$2a$10$iZJ0aueyU45SZ5FYj6fAq.C5WzZKgIDpgJ7mFv5LRlNCp8zqgxDUO', 'System Administrator', 'ADMIN', 'Administration', TRUE),
('faculty', 'faculty@kluniversity.in', '$2a$10$iZJ0aueyU45SZ5FYj6fAq.C5WzZKgIDpgJ7mFv5LRlNCp8zqgxDUO', 'Prof. Ananya Sharma', 'FACULTY', 'Computer Science', TRUE),
('student', 'student@kluniversity.in', '$2a$10$iZJ0aueyU45SZ5FYj6fAq.C5WzZKgIDpgJ7mFv5LRlNCp8zqgxDUO', 'Aarav Patel', 'STUDENT', 'Computer Science', TRUE);

-- Students
INSERT IGNORE INTO students (student_code, name, department, email, marks, phone, status) VALUES
('WTN-2026-001', 'Aarav Patel', 'Computer Science', 'aarav.patel@student.edu', 88.5, '+91-9876543210', 'ACTIVE'),
('WTN-2026-002', 'Diya Verma', 'Information Technology', 'diya.verma@student.edu', 92.0, '+91-9876543211', 'ACTIVE'),
('WTN-2026-003', 'Rohan Deshmukh', 'Electronics & Communication', 'rohan.deshmukh@student.edu', 76.5, '+91-9876543212', 'ACTIVE'),
('WTN-2026-004', 'Sneha Reddy', 'Computer Science', 'sneha.reddy@student.edu', 84.0, '+91-9876543213', 'ACTIVE'),
('WTN-2026-005', 'Vikramaditya Iyer', 'Mechanical Engineering', 'vikram.iyer@student.edu', 69.5, '+91-9876543214', 'ACTIVE'),
('WTN-2026-006', 'Neha Gupta', 'Information Technology', 'neha.gupta@student.edu', 91.5, '+91-9876543215', 'ACTIVE'),
('WTN-2026-007', 'Karthik Nair', 'Electrical Engineering', 'karthik.nair@student.edu', 36.0, '+91-9876543216', 'ACTIVE'),
('WTN-2026-008', 'Priya Menon', 'Computer Science', 'priya.menon@student.edu', 79.0, '+91-9876543217', 'ACTIVE');

-- Courses
INSERT IGNORE INTO courses (course_code, course_name, department, credits, instructor, description) VALUES
('CS301', 'Enterprise Java & Spring Boot', 'Computer Science', 4, 'Prof. Ananya Sharma', 'Spring Boot, Spring Data JPA, REST APIs, and Microservices.'),
('CS302', 'React & Modern Frontend Engineering', 'Computer Science', 4, 'Prof. Siddharth Bose', 'Component architecture, Hooks, React Router, and Axios integration.'),
('IT305', 'Cloud & Distributed Systems', 'Information Technology', 3, 'Dr. Rajeshwar Rao', 'Service discovery, API Gateways, Resilience4J, and Apache Kafka.'),
('EC204', 'Digital Signal Processing', 'Electronics & Communication', 4, 'Dr. Meera Nair', 'Discrete-time signals, FFT, and embedded DSP architectures.'),
('ME210', 'Industrial Robotics & Automation', 'Mechanical Engineering', 3, 'Dr. Suresh Kulkarni', 'Kinematics, actuators, and automated manufacturing cells.'),
('EE202', 'Power Electronics & Drives', 'Electrical Engineering', 4, 'Dr. Kavitha Subramanian', 'Converters, inverters, and smart grid control systems.');

-- Course Assignments
INSERT IGNORE INTO student_courses (student_id, course_id, status) VALUES
(1, 1, 'ENROLLED'),
(1, 2, 'ENROLLED'),
(2, 1, 'ENROLLED'),
(2, 3, 'ENROLLED'),
(3, 4, 'ENROLLED'),
(4, 1, 'ENROLLED'),
(5, 5, 'ENROLLED'),
(6, 3, 'ENROLLED'),
(7, 6, 'ENROLLED');

-- Marks
INSERT IGNORE INTO marks (student_id, course_id, course_name, exam_type, marks_obtained, max_marks, percentage, grade, status, remarks) VALUES
(1, 1, 'Enterprise Java & Spring Boot', 'FINAL', 89.0, 100.0, 89.0, 'A+', 'PASS', 'Excellent microservice implementation'),
(1, 2, 'React & Modern Frontend Engineering', 'FINAL', 88.0, 100.0, 88.0, 'A', 'PASS', 'Clean UI architecture'),
(2, 1, 'Enterprise Java & Spring Boot', 'FINAL', 94.0, 100.0, 94.0, 'O', 'PASS', 'Outstanding problem solving'),
(2, 3, 'Cloud & Distributed Systems', 'FINAL', 90.0, 100.0, 90.0, 'A+', 'PASS', 'Strong Kafka integration'),
(3, 4, 'Digital Signal Processing', 'FINAL', 76.5, 100.0, 76.5, 'B+', 'PASS', 'Good analytical performance'),
(4, 1, 'Enterprise Java & Spring Boot', 'FINAL', 84.0, 100.0, 84.0, 'A', 'PASS', 'Solid JPA & REST work'),
(5, 5, 'Industrial Robotics & Automation', 'FINAL', 69.5, 100.0, 69.5, 'B', 'PASS', 'Satisfactory lab completion'),
(6, 3, 'Cloud & Distributed Systems', 'FINAL', 91.5, 100.0, 91.5, 'O', 'PASS', 'Top scorer in distributed tracing'),
(7, 6, 'Power Electronics & Drives', 'FINAL', 36.0, 100.0, 36.0, 'F', 'FAIL', 'Needs supplementary exam');
