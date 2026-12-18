## Dev notes

This folder contains the module panels shown inside `MainFrame`'s card workspace.
Implemented panels are `PharmacyPanel`, `BillingPanel` (Member D), `QueuePanel` and
`ConsultationPanel` (Member C). The rest are Member A/B stubs and appear as placeholders
in the shell until implemented.

Status

- `PharmacyPanel` (implemented D): two tabs — medication catalogue with stock counts and
  LOW flags (add medicine, receive stock), and open prescriptions (dispense per-line
  quantities or reject with a reason). Subscribes to `StockLow` / `PrescriptionDispensed`
  and calls `DispensingService`.
- `BillingPanel` (implemented D): invoice list, selected invoice's lines and payments;
  create invoice, add charge line, open `PaymentDialog`; totals/balances come from the
  injected `PriceCalculator`; refreshes on `PaymentReceived`.
- `QueuePanel` (implemented C): check-in form (appointment, doctor, priority), waiting
  list ordered by `QueuePriorityPolicy`, token display and per-doctor counts, Call Next
  and Mark No-Show. Refreshes on `VisitCompleted`.
- `ConsultationPanel` (implemented C): patient header, vitals, diagnosis, tests,
  prescription lines editor, history pane and Complete Visit button; delegates the
  complete action to `CompleteVisitHandler` (wired to `MainFrame.completeVisit`).
- `DashboardPanel`, `ReportsPanel`, `AdministrationPanel` (stubs A): planned dashboard,
  report and admin screens. Note `MainFrame` currently uses `ui.DashboardCard` for the
  dashboard and shows placeholders for Reports and Administration.
- `PatientsPanel`, `DoctorsPanel`, `BookingPanel` (stubs B): planned patient registry,
  doctor list and booking screens.

for a consultation completion (`ConsultationPanel` -> `MainFrame.completeVisit`) this is
how it works

```
   doctor fills header (appointment/patient/doctor), vitals, diagnosis, tests,
   adds prescription lines (code + qty) -> Complete Visit
            |
   ConsultationPanel validates required appointment & diagnosis locally
            |
   CompleteVisitHandler.completeVisit(appointmentId, diagnosis, vitals, tests, items)
            |
   ConsultationService.start(appointmentId, patientId, doctorId) -> C-n
   saveVitals, addTests, saveDiagnosis
   prescription lines -> new Prescription(RX id) saved in prescriptions repo
   ConsultationService.complete(consultationId) -> filed in MedicalRecord
   EventBus.publish(VisitCompleted)
            |
            v
   QueuePanel listens for VisitCompleted and refreshes; errors revert the draft
```

Notes

- Every implemented panel receives its services and repositories through its constructor;
  no panel opens files or constructs collaborators.
- Panels expose `refresh()` so `MainFrame` can reload them when the user switches screens
  and event handlers can trigger a refresh after background changes.
- `MainFrame` adds `PharmacyPanel`, `BillingPanel`, `QueuePanel` and `ConsultationPanel`
  only when the signed-in role has at least one related permission.
