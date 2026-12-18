## Dev notes

This folder is Member B's people module: patients, doctors, departments and the weekly
working schedule. **Current status: stub files with `TODO(B)` specifications only**; the
UI shows placeholders until Member B implements them.

Planned files and rules (from the TODO headers)

- `Patient`: id, name, phone, birthDate, address, emergencyContact, active; `rename`,
  `updateContact`, `deactivate`, `activate`, `isActive`; non-empty name/phone and birth
  date not in the future; duplicate key is name + birthDate + phone (checked by
  `PatientService`).
- `Doctor`: id, name, departmentId, specialty, fee (`BigDecimal`), schedule, active;
  `slotsOn(date)` delegates to `WorkingSchedule`; `isAvailableOn(date)`; deactivating
  keeps future appointments and only refuses new bookings.
- `Department`: id, name, description; `rename`, `describe`; cannot be deleted while a
  doctor references it.
- `WorkingSchedule`: days of week, start time, slot minutes, end time; `slotsOn(date)`
  returns that day's slot start times; `validate()` checks positive slot length and end
  after start.

Planned booking flow (once implemented by Member B and wired in `CareFlowApp`)

```
BookingPanel / BookingDialog
         |
         v
AppointmentService.book(patientId, doctorId, date, start)
         |
         v
validation chain: PermissionHandler -> PatientActive -> DoctorActive -> Schedule -> SlotFree
         |
         v
Doctor.slotsOn(date) / WorkingSchedule.slotsOn(date)  -> pick a free slot
         |
         v
Appointment + state machine (domain/scheduling)
```

Notes

- `service/PatientService`, `service/AppointmentService` and `ui/screens/PatientsPanel`,
  `DoctorsPanel`, `BookingPanel` are the callers that will use these entities.
- The rest of the app must not depend on these classes until Member B lands them; the
  current `MainFrame` shows a placeholder for the Patients, Doctors and Appointments cards.
