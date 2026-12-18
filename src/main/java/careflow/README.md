## Dev notes

This folder is the root package of CareFlow, a smart hospital management system built
with Java Swing and plain CSV file persistence. The code is split by layer and by module
owner so each feature stays in one place.

```
careflow
├── app/          composition root: builds repositories, services and frames
├── core/         shared result types, exceptions and Identifiable
├── domain/       business entities and rules (people, scheduling, care, pharmacy, billing)
├── persistence/  repository contract, CSV serializer/adapter and file repository
├── platform/     Clock, EventBus, IdGenerator, ActivityLog and platform events
├── report/       daily, revenue and stock reports (Member A)
├── security/     login, password hashing, sessions, roles and permissions
├── service/      application actions and validation chain
└── ui/           Swing frames, screens, dialogs and theme
```

How a request travels through the layers

```
MainFrame / screen / dialog
            |
            v
   service (DispensingService, PaymentService, QueueService, ConsultationService, ...)
            |
            v
   domain entity rules + persistence Repository
            |
            v
   FileRepository -> StorageAdapter -> data/*.csv (with backups in data/backup)
```

Notes

- Business refusals the user can fix travel back as `OperationResult` with a `ResultCode`.
- Exceptions are reserved for broken invariants and infrastructure failures
  (`HospitalException` and its subclasses in `core/exception`).
- UI classes never build repositories or services themselves; `app/CareFlowApp` injects
  them through constructors.
- Each package folder carries its own `README.md` with the flow of its main operation.
- A terminal launcher `MainFrame.java` at the repo root calls `careflow.app.CareFlowApp`.
