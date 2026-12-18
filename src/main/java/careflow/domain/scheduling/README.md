## Dev notes

This folder is Member B's scheduling module: time slots, slot allocation and the
`Appointment` entity whose lifecycle is delegated to state objects in `states/`.
**Current status: stub files with `TODO(B)` specifications only.**

Planned files

- `TimeSlot`: doctorId, date, start; `key()` is `doctorId|date|start`, with `equals`/
  `hashCode` on the key and `overlaps(other)`.
- `SlotAllocationStrategy`: interface `LocalTime choose(Doctor doctor, LocalDate date,
  Set<LocalTime> taken)`; selected in `CareFlowApp` so the allocation rule stays pluggable.
- `LeastLoadedStrategy`: earliest free slot of the day.
- `Appointment`: id, patientId, doctorId, `TimeSlot slot`, `AppointmentState state`,
  createdAt; `book`, `checkIn`, `start`, `complete`, `cancel`, `reschedule(slot)` delegate
  to the current state; `setState` is package-private.

Planned flow for booking and moving an appointment

```
book(patientId, doctorId, date, start)
        |
   AppointmentService validates the chain (permission, active patient/doctor,
   within schedule, slot free) and picks a free TimeSlot via SlotAllocationStrategy
        |
        v
   Appointment(BookedState) --checkIn--> CheckedInState --start--> InConsultationState
        |                                   |                         |
        | cancel                            | cancel                  | complete
        v                                   v                         v
   CancelledState                      CancelledState            CompletedState
        ^
        | no-show / cancel paths
   NoShowState

reschedule(slot) is allowed from BookedState (refused once checked in/consulting)
```

Notes

- `states/` holds one class per status (`Booked`, `CheckedIn`, `InConsultation`,
  `Completed`, `Cancelled`, `NoShow`) plus the `AppointmentState` interface.
- `AppointmentService` (in `service/`) will publish `AppointmentBooked` /
  `AppointmentCancelled` once implemented and is currently a stub.
- The current running app reaches the booking screens as placeholders in `MainFrame`.
