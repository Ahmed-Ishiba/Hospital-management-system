## Dev notes

This folder is the state machine for an `Appointment` (Member B).
**Current status: stub files with `TODO(B)` specifications only.**

Each state decides which lifecycle events are allowed and returns an `OperationResult`
with `INVALID_TRANSITION` for refused events.

```
AppointmentState (interface)
   ├── BookedState           allows checkIn, cancel, reschedule
   ├── CheckedInState        allows start, cancel
   ├── InConsultationState   allows complete
   ├── CompletedState        terminal (all events refused)
   ├── CancelledState        terminal (all events refused)
   └── NoShowState           terminal (all events refused)
```

Transition diagram

```
        checkIn          start           complete
Booked --------> CheckedIn -----> InConsultation --------> Completed
  |                 |                   |
  | cancel          | cancel            | (cancel refused)
  v                 v                   x
Cancelled        Cancelled
  ^
  | no-show / cancel from Booked at the scheduled time
NoShow
```

Notes

- `Appointment` delegates `book`, `checkIn`, `start`, `complete`, `cancel` and
  `reschedule(slot)` to the current state object and updates the state through the
  package-private `setState`.
- State classes are package-private collaborators; callers interact with `Appointment`.
- Will be wired by `AppointmentService` and driven by `BookingPanel`/`BookingDialog` once
  Member B implements both sides.
