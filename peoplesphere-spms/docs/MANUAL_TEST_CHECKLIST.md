# Manual testing checklist

Demo password for every demo account (local development only): `Demo@12345`
Accounts: HR001, HR002 (HR) · EMP001, EMP002, EMP003 (EMPLOYEE). Open http://localhost:8080

| # | Step | Expected result |
|---|------|-----------------|
| 1 | Open `/hr/dashboard` while logged out | Redirected to the login page |
| 2 | Login tab **HR Administrator**, `HR001` + password | HR dashboard with 5 summary cards and 4 charts |
| 3 | Sign out, login tab **Employee**, `EMP001` | Employee dashboard with welcome banner, balances, latest payslip |
| 4 | Login tab **HR Administrator** with `EMP001` | Red message: "Access denied. This account is not authorized for HR Administrator access." |
| 5 | Login tab **Employee** with `HR001` | Rejected with a message to use HR Administrator Login |
| 6 | Wrong password for any account | "Invalid Employee ID/email or password." (same message for unknown users) |
| 7 | Logged in as EMP001, type `/hr/employees` in the address bar | 403 Access denied page |
| 8 | Logged in as EMP001, open `/my/payslips/<id of EMP002's payslip>` (find id by logging in as HR → Payroll) | 403 Access denied page |
| 9 | Login with the registered email `rahul.verma@peoplesphere.example` | Works exactly like EMP001 |
| 10 | HR → Employee Management → Add employee (role Employee, password `Pass1234`) | New ID `EMP004` generated; login works with the new password |
| 11 | Add employee with an existing email | Error "An employee with this email already exists." |
| 12 | Edit an employee, change department/salary | Saved; audit entry appears on HR dashboard "Recent activity" |
| 13 | HR001 edits own role | Select is disabled; server also rejects a forged change |
| 14 | Deactivate EMP003, then try to login as EMP003 | "This account is inactive…"; employee record and history remain visible |
| 15 | HR → Departments → delete Engineering | Blocked because it has active employees |
| 16 | EMP002: My Attendance → Check in | Status Present/Late; second check-in shows an error |
| 17 | EMP002: Check out | Hours computed; status becomes Half Day if under 4 h |
| 18 | HR → Attendance → Correct a record without a reason | Validation error; with a reason the record shows a pencil icon |
| 19 | HR → Attendance → Mark absences for today | Employees with no record/leave are marked Absent |
| 20 | EMP002: Apply for leave, end date before start date | Validation error |
| 21 | EMP002: apply Casual leave for next week | Request is Pending; balance shows 1 pending day; HR001/HR002 receive notifications |
| 22 | EMP002: apply for overlapping dates | Overlap error |
| 23 | EMP002: apply 20 working days of Casual leave | Insufficient balance error |
| 24 | HR001 applies for leave, then opens Leave Management | Own request shows "Needs another HR approver" (no buttons) |
| 25 | HR002 approves HR001's request | Status Approved with reviewer and timestamp; balance moves pending → used |
| 26 | HR rejects a request without comment | Error "A comment is required when rejecting" |
| 27 | EMP002 cancels a pending request | Reserved days are released |
| 28 | EMP002 cancels a future approved request | Used days are restored |
| 29 | HR → Payroll → Generate for current month, all employees | One payslip per employee; running again shows "already exist" error |
| 30 | HR → Payroll → Mark paid | Status Paid with today's date; employee is notified |
| 31 | Employee → My Payslips → View → Print | Print preview shows only the payslip (no sidebar) |
| 32 | HR → Reports → each of 7 reports; apply filters; Export CSV | Filtered table, paging, CSV downloads with all rows |
| 33 | Notifications: open page, mark one read, mark all read | Unread badge decreases, then disappears |
| 34 | My Profile: change phone/address | Saved; name/department/salary are read-only |
| 35 | My Profile → Change password with wrong current password | Error; correct change then login with new password works |
| 36 | Click Logout, press Browser Back | Login page / redirected to login; protected pages inaccessible |
| 37 | Resize the browser to phone width | Sidebar collapses into a menu button; tables scroll horizontally |
