## Dev notes

This folder holds the small platform services shared by every module: time, events,
id generation, activity history and small event/record types.

Files

- `Clock` / `SystemClock`: `now()` and `today()` source, implemented with the real system
  clock so tests can inject a fake one.
- `EventBus`: synchronous publish/subscribe. `subscribe(Class<E>, Consumer<E>)` registers
  a listener and `publish(E)` calls every listener for the event's exact class; a failing
  listener is printed but never stops the others.
- `IdGenerator`: creates ids from persistent counters in `<data>/sequences.csv`. Notable
  formats: `INV-<year>-NNNN` (per year), `D-01`, `P-1001` (patient ids start at 1001),
  `PAY-0001`, and generic `<PREFIX>-NNNN`. It saves before returning an id and rolls the
  counter back if saving fails.
- `ActivityLog` / `ActivityEntry`: in-memory feed for the dashboard. `ActivityLog` can
  subscribe to `PaymentReceived`, `PrescriptionDispensed` and `StockLow` and records one
  entry per event; `recent(limit)` returns newest first.
- `VisitCompleted`: record event published once a consultation closes an appointment
  (`appointmentId`, `patientId`, `doctorId`, `consultationId`, `at`).
- `Session`: an immutable snapshot of a signed-in identity (userId, username, role,
  permissions set) with `has`/`require`; `security.Session` is the live login session used
  by `AuthService` and the screens, while this platform-class model is available for
  simpler permission checks.

for the event flow (`EventBus`) this is how it works

```
   DispensingService.dispense() -----> publish(PrescriptionDispensed)
                                              |
   PaymentService.pay() -------------> publish(PaymentReceived)
                                              |
   DispensingService after low stock -> publish(StockLow)
                                              |
   MainFrame completeVisit() --------> publish(VisitCompleted)
                                              |
                    +-------------------------+---------------------------+
                    v                         v                           v
            ActivityLog records      DashboardCard.refresh()       QueuePanel.refresh()
```

Notes

- `IdGenerator` uses `sequences.csv` with columns `prefix,nextValue`, so ids stay unique
  across restarts.
- `SystemClock` is the concrete `Clock` wired in `CareFlowApp`.
- Events are delivered on the publishing thread; Swing listeners wrap UI refreshes in
  `SwingUtilities.invokeLater`.
- `VisitCompleted.java` was added by the shell work so `QueuePanel` can listen for it even
  though Member B/C's full appointment-to-consultation pipeline is still stubbed.
