## Dev notes

This folder is the top-level Swing UI: the login frame, the post-login application shell
and the dashboard card. Screens live in `screens/`, dialogs in `dialogs/`.

Files

- `LoginFrame` (implemented): username + password form with inline error label. It calls
  `AuthService.login(username, password.toCharArray())`; on success it hands the `User` to
  the callback supplied by `CareFlowApp` and closes itself.
- `MainFrame` (implemented): application shell with a permission-filtered sidebar, header
  showing the signed-in user/role and active screen, a `CardLayout` workspace, and a status
  strip with the active module and a live clock. Sign-out confirms, calls
  `authService.logout()`, closes the window and invokes the callback that reopens
  `LoginFrame`. It accepts a `MainFrame.Services` bundle injected by `CareFlowApp`.
- `DashboardCard` (implemented): four KPI cards (open prescriptions, unpaid invoices,
  low-stock items, collected today), a low-stock table and a recent activity table; it
  subscribes to `StockLow`, `PrescriptionDispensed` and `PaymentReceived` and refreshes on
  the EDT.

for the UI lifecycle this is how it works

```
            CareFlowApp.showLogin()
                      |
                LoginFrame (username, password)
                      |
             AuthService.login() --> OperationResult<User>
                      | failure: inline error label, stay open
                      | success
                      v
            CareFlowApp.openMainFrame(user)
                      |
            MainFrame.Services { authorization, clock, events, activityLog,
              medications, stock, prescriptions, invoices, dispensing, payments,
              pricing, ids, queueService, consultations }
                      |
            LoginFrame disposes, MainFrame becomes visible
                      |
            sidebar entries filtered by:
              VIEW_DASHBOARD   -> DashboardCard
              VIEW_PATIENTS    -> placeholder (Member B)
              VIEW_DOCTORS     -> placeholder (Member B)
              VIEW_APPOINTMENTS-> placeholder (Member B)
              VIEW_QUEUE       -> QueuePanel
              VIEW/MANAGE_MEDICAL_RECORDS -> ConsultationPanel
              VIEW/MANAGE_INVENTORY or DISPENSE_MEDICATION -> PharmacyPanel
              VIEW/MANAGE_BILLING -> BillingPanel
              VIEW_REPORTS     -> placeholder (Member A)
              MANAGE_USERS/STAFF/CONFIGURATION -> placeholder (Member A)
                      |
              switching screen calls panel.refresh() and updates header/status
                      |
                Sign out --> authService.logout() --> back to LoginFrame
```

Notes

- `MainFrame` constructs no services or repositories itself; everything comes through the
  `Services` record.
- When a screen has no work yet, the shell shows a centered placeholder card naming the
  owning member so the app still starts and stays navigable.
- `LoginFrame` and `MainFrame` live directly in `careflow.ui`; dialogs and panels use the
  matching subpackages.
