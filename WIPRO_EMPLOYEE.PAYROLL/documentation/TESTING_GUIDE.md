# Testing Guide & End-to-End Case Study Walkthrough

## 1. End-to-End Case Study Scenario
1. **Employee Login**: Open `http://localhost:5173/login` and sign in as `john.doe@company.com` / `Employee@123`.
2. **Apply for Leave**: Go to **Leave Application**, choose **Paid Leave** (or **Unpaid Leave** to see salary deduction), select future weekday dates, enter a reason, and click **Submit Leave Application**.
3. **Manager Login**: Logout and sign in as `manager.eng@company.com` / `Manager@123`.
4. **View Pending Queue**: Navigate to **Leave Approval** (or the pending list on **Manager Dashboard**).
5. **Approve Request**: Click **Approve**, enter feedback, and confirm.
6. **Verify Integration**:
   - LeaveService deducts the employee's balance.
   - AttendanceService marks the approved weekdays as `ON_LEAVE`.
   - NotificationService creates a `LEAVE_APPROVED` notification for John Doe.
7. **Admin Payroll Run**: Logout and sign in as `admin@company.com` / `Admin@123`. Go to **Payroll Processing**, pick the current month/year, and click **Process All**.
8. **Duplicate Protection Check**: Click **Process All** again — previously processed employees are safely skipped with `409 Conflict` protection.
9. **Employee Payslip Download**: Sign back in as `john.doe@company.com`, verify the new **Payslip Ready** notification, go to **Payslip History**, preview the breakdown, and click **PDF** to download the official PDF payslip.

## 2. Running Unit Tests
```bash
cd backend
mvn test
```
Included automated tests:
- `AuthServiceTest`: Verifies valid JWT issuance on login and `401 Unauthorized` on invalid passwords.
- `PayrollCalculationTest`: Verifies exact Gross/Deduction/Unpaid-Leave/Net Salary calculation formulas and confirms OpenPDF generates valid `%PDF` byte streams.

## 3. Postman Collection
Import `postman-collection/Employee-Management-Payroll.postman_collection.json` into Postman. Executing any **Login** request automatically stores the JWT token in the `{{token}}` collection variable for all subsequent requests.
