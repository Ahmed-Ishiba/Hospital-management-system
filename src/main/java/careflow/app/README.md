## Dev notes

This folder holds the composition root (`CareFlowApp`), the only class that names concrete
implementations and decides which ones to wire together.

for the startup file (`CareFlowApp.main`) this is how it works

```
             java MainFrame  (default-package launcher at repo root)
                    |
                    v
              CareFlowApp.start()
                    |
          resolve data dir: -Dcareflow.data=... or ./data
                    |
          create directories + RepositoryFactory
                    |
          users.csv empty? -- yes --> seed one demo account per role (hashed PBKDF2)
                    | no
                    v
        build Session -> AuthService, IdGenerator, EventBus, SystemClock
                    |
        build in-memory medication / stock / prescription / invoice / payment repos
                    |
        build pricing:  Base -> DiscountDecorator(10%) -> LimitGuard(max 500)
                    |
        build DispensingService, PaymentService, QueueService, ConsultationService,
              ActivityLog (subscribes to PaymentReceived, PrescriptionDispensed, StockLow)
                    |
                    v
              show LoginFrame
                    |
             login succeeds
                    |
                    v
        build MainFrame.Services and open MainFrame
                    |
             user signs out
                    |
                    v
             show LoginFrame again
```

Notes

- Demo accounts seeded on a fresh `users.csv`: `admin`, `reception`, `doctor`,
  `pharmacist`, `accountant` (passwords are shown once in the startup dialog).
- Users persist through `RepositoryFactory.userRepository()` into `data/users.csv`.
  Pharmacy and billing aggregates currently use a private in-memory repository until
  Member A adds serializers and factory methods for them.
- `MainFrame.Services` is the read-only bundle passed from the composition root to the
  UI so screens never construct services themselves.
- Startup errors are caught and shown in a dialog instead of dying silently.
