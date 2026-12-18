## Dev notes

This folder holds the chain-of-responsibility validators used before an appointment or
schedule action. **Partially implemented:** `ValidationHandler` and `PermissionHandler`
are done; the remaining handlers are Member B stubs (`TODO(B)`).

Files

- `ValidationHandler` (implemented): abstract handler with `setNext(handler)` and a final
  `handle()` that calls `validate()` and, on success, forwards to the next handler.
- `PermissionHandler` (implemented): validates that the current `security.Session` holds
  the required `Permission`; returns `ResultCode.NOT_AUTHORIZED` on failure.
- `PatientActiveHandler` (stub B): refuses bookings for inactive patients.
- `DoctorActiveHandler` (stub B): refuses bookings for inactive doctors.
- `ScheduleHandler` (stub B): refuses times outside the doctor's schedule.
- `SlotFreeHandler` (stub B): refuses a slot already taken by another appointment.

for a chain check (`ValidationHandler.handle`) this is how it works

```
   handler1.setNext(handler2).setNext(handler3)
   (note: setNext returns the next handler so chains are built left to right)

   handle()
      |
      v
   result = validate()
      |
      +-- result failed? --> return failure (short-circuit, stop the chain)
      |
      +-- nextHandler != null? --> return nextHandler.handle()
      |
      v
   success()
```

Planned booking chain (once Member B completes the service)

```
PermissionHandler -> PatientActiveHandler -> DoctorActiveHandler -> ScheduleHandler
                  -> SlotFreeHandler -> book the appointment
```

Notes

- Each handler returns `OperationResult<Void>`; `success()` / `failure(code, message)`
  helpers come from the base class.
- `PermissionHandler` converts `SecurityException` from `session.require(...)` into
  `NOT_AUTHORIZED` instead of throwing.
