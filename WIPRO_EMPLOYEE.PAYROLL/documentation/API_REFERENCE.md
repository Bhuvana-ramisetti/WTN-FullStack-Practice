# REST API Reference

All protected endpoints require `Authorization: Bearer <JWT>` and are routed through the API Gateway at `http://localhost:8080`.

## Auth Service (`/api/auth`)
| Method | Endpoint | Access | Description |
|---|---|---|---|
| POST | `/api/auth/register` | Public | Self-register employee account |
| POST | `/api/auth/admin/create-user` | ADMIN | Create user with any role |
| POST | `/api/auth/login` | Public | Authenticate & receive JWT |
| POST | `/api/auth/logout` | Auth | Revoke current JWT token |
| POST | `/api/auth/forgot-password` | Public | Generate 30-min reset token |
| POST | `/api/auth/reset-password` | Public | Reset password with token |
| POST | `/api/auth/change-password` | Auth | Change logged-in password |
| GET | `/api/auth/me` | Auth | Get current user profile |
| GET | `/api/auth/users` | ADMIN | List all user accounts |

## Department Service (`/api/departments`)
| Method | Endpoint | Access | Description |
|---|---|---|---|
| GET | `/api/departments` | Auth | List all departments with headcount |
| GET | `/api/departments/{id}` | Auth | Department details & assigned employees |
| GET | `/api/departments/{id}/employees` | Auth | Employees in department |
| POST | `/api/departments` | ADMIN | Create department |
| PUT | `/api/departments/{id}` | ADMIN | Update department |
| PUT | `/api/departments/{id}/assign-manager` | ADMIN | Assign department manager |
| DELETE | `/api/departments/{id}` | ADMIN | Delete empty department |

## Employee & Performance Service (`/api/employees`, `/api/performance`)
| Method | Endpoint | Access | Description |
|---|---|---|---|
| GET | `/api/employees?q=&departmentId=&status=` | ADMIN, MANAGER | Search & filter employees |
| GET | `/api/employees/me` | Auth | Logged-in employee's profile |
| GET | `/api/employees/{id}` | Owner/Mgr/Admin | View profile |
| POST | `/api/employees` | ADMIN | Create employee (+ optional login) |
| PUT | `/api/employees/{id}` | Owner/Admin | Update profile |
| PATCH | `/api/employees/{id}/status?status=` | ADMIN | Activate/deactivate |
| GET | `/api/employees/stats/dashboard` | Auth | Org employee metrics |
| GET | `/api/performance` | Auth | List performance reviews |
| POST | `/api/performance` | ADMIN, MANAGER | Publish review |
| GET | `/api/performance/reports/summary?year=` | Auth | Department & rating analytics |

## Attendance Service (`/api/attendance`)
| Method | Endpoint | Access | Description |
|---|---|---|---|
| POST | `/api/attendance/check-in` | Auth | Daily check-in |
| POST | `/api/attendance/check-out` | Auth | Daily check-out & hours calc |
| GET | `/api/attendance/today` | Auth | Today's attendance record |
| GET | `/api/attendance/my?month=&year=` | Auth | Personal monthly logs |
| GET | `/api/attendance/employee/{id}/summary` | Auth | Monthly summary (used by Payroll) |
| GET | `/api/attendance/report` | ADMIN, MANAGER | Dept/Org attendance report |
| POST | `/api/attendance/manual` | ADMIN, MANAGER | Record/update manual entry |

## Leave Service (`/api/leaves`)
| Method | Endpoint | Access | Description |
|---|---|---|---|
| POST | `/api/leaves` | Auth | Submit leave application |
| GET | `/api/leaves/my` | Auth | Personal leave history |
| GET | `/api/leaves/balances/my` | Auth | Personal leave balances |
| GET | `/api/leaves?status=&departmentId=` | ADMIN, MANAGER | View leave requests |
| PUT | `/api/leaves/{id}/approve` | ADMIN, MANAGER | Approve (updates balance, attendance & notifies) |
| PUT | `/api/leaves/{id}/reject` | ADMIN, MANAGER | Reject & notify employee |
| PUT | `/api/leaves/{id}/cancel` | Owner/Admin | Cancel pending request |
| GET | `/api/leaves/employee/{id}/summary` | Auth | Paid vs unpaid leave days (used by Payroll) |

## Payroll & Payslip Service (`/api/salaries`, `/api/payroll`)
| Method | Endpoint | Access | Description |
|---|---|---|---|
| GET | `/api/salaries` | ADMIN, MANAGER | List salary structures |
| GET | `/api/salaries/employee/{id}` | Owner/Admin | Employee salary structure |
| POST | `/api/salaries` | ADMIN | Create/update salary structure |
| POST | `/api/payroll/process` | ADMIN | Process single employee payroll |
| POST | `/api/payroll/process-all` | ADMIN | Batch process active employees |
| GET | `/api/payroll/records?month=&year=` | ADMIN, MANAGER | Payroll history |
| PUT | `/api/payroll/records/{id}/mark-paid` | ADMIN | Mark record as PAID |
| GET | `/api/payroll/payslips/my` | Auth | Personal payslips |
| GET | `/api/payroll/payslips` | ADMIN | All payslips |
| GET | `/api/payroll/payslips/{id}/pdf` | Owner/Admin | Download PDF payslip |

## Notification Service (`/api/notifications`)
| Method | Endpoint | Access | Description |
|---|---|---|---|
| GET | `/api/notifications/my` | Auth | User & broadcast notifications |
| GET | `/api/notifications/unread-count` | Auth | Badge count |
| PUT | `/api/notifications/{id}/read` | Auth | Mark as read |
| PUT | `/api/notifications/mark-all-read` | Auth | Mark all as read |
| POST | `/api/notifications/broadcast` | ADMIN | Company-wide announcement |
| DELETE | `/api/notifications/{id}` | Auth | Delete notification |
