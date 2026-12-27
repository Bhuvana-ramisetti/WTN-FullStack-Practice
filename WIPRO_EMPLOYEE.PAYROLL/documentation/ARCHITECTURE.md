# System Architecture

## High-Level Overview

```
                     ┌──────────────────────────┐
                     │   React.js Frontend      │
                     │   (Vite · Port 5173)     │
                     └────────────┬─────────────┘
                                  │ REST / JWT (Bearer)
                                  ▼
                     ┌──────────────────────────┐
                     │   Spring Cloud Gateway   │
                     │   (Port 8080) · CORS     │
                     │   JWT GlobalFilter       │
                     └────────────┬─────────────┘
                                  │ Load-Balanced via Eureka (8761)
    ┌──────────┬──────────┬───────┴───┬──────────┬──────────┬──────────┐
    ▼          ▼          ▼           ▼          ▼          ▼          ▼
  Auth     Employee  Department  Attendance    Leave     Payroll  Notification
 (8081)     (8082)     (8083)      (8084)     (8085)     (8086)      (8087)
    │          │          │           │          │          │          │
 ems_auth ems_employee ems_dept  ems_attend  ems_leave ems_payroll ems_notif
```

## Inter-Service Communication (OpenFeign + JWT Propagation)
- **AuthService → EmployeeService**: On self-registration, creates a linked employee profile record.
- **EmployeeService → DepartmentService / AuthService / AttendanceService**: Resolves department names, provisions login accounts when Admin creates an employee, syncs activation status & department updates, and pulls attendance metrics for performance reviews.
- **DepartmentService → EmployeeService**: Aggregates department headcount, validates safe deletion, and resolves manager names.
- **LeaveService → AttendanceService & NotificationService**: On approval, marks approved leave dates as `ON_LEAVE` in AttendanceService and dispatches decision notifications to the employee. On submission, notifies managers.
- **PayrollService → AttendanceService, LeaveService, EmployeeService & NotificationService**: Fetches monthly attendance and approved leave summaries (distinguishing paid vs unpaid leave), computes gross/deductions/net salary, persists immutable payroll records, generates OpenPDF payslips, and notifies employees.

## Security Design
- Stateless HMAC-SHA256 JWT tokens signed with `JWT_SECRET`.
- Passwords hashed with `BCryptPasswordEncoder`.
- Double-layer verification: Gateway validates JWT & attaches identity headers; every microservice also enforces Spring Security RBAC (`@PreAuthorize`) independently.
- Token revocation table (`revoked_tokens`) supports server-side logout invalidation.
- Time-limited reset tokens (`password_reset_tokens`) support forgot/reset password workflows.
