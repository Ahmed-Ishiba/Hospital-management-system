## Dev notes

This folder is the clinical care side owned by Member C: consultation records, the
medical history, and the waiting queue model. The matching services live in
`service/ConsultationService` and `service/QueueService`.

Files

- `Consultation`: one visit's notes (symptoms, vitals, tests, diagnosis, completed flag).
  Edits are refused once completed; `complete()` requires a non-blank diagnosis.
- `MedicalRecord`: completed consultations only; `consultationsOf(patientId)` returns
  newest first and `lastVisit(patientId)` gives the latest one.
- `QueueEntry`: a waiting patient with token, priority, arrival sequence, status and call
  count; `markCalled`, `markServed`, `markNoShow` guard transitions.
- `Priority`: `EMERGENCY(0)`, `URGENT(1)`, `NORMAL(2)`; lower rank is served first.
- `QueuePriorityPolicy` / `PriorityThenArrivalPolicy`: ordering strategy that filters
  WAITING entries and sorts by priority rank, then arrival sequence.
- `QueueStatus`: `WAITING`, `CALLED`, `SERVED`, `NO_SHOW`.

for completing a consultation (`ConsultationService.complete`) this is how it works

```
   consultation draft (id C-n) created by start(appointmentId, patientId, doctorId)
                     |
        saveSymptoms / saveVitals / addTests / saveDiagnosis  (draft only)
                     |
                 complete(id)
                     |
        diagnosis blank? -- yes --> IllegalStateException CONSULTATION_INCOMPLETE
                     |
                     v
             consultation.complete()  (now read-only)
                     |
                     v
        MedicalRecord.add(consultation)  (visible in patient history)
```

for the waiting queue (`QueueService`) this is how it works

```
   checkIn(appointmentId, priority)
        |
        active entry (WAITING/CALLED) for same appointment? -- yes --> ALREADY_CHECKED_IN
        |
        new QueueEntry(id Q-n, token T-00n, priority, arrivalSeq=n)
        |
   callNext() --> policy.order(entries) --> first WAITING becomes CALLED, callCount++
        |
   markServed(entryId) / markNoShow(entryId)  (QueuePanel actions)
```

Notes

- Queue and consultation state is currently in-memory inside the services; restarting the
  app clears it.
- `QueuePanel` refreshes from the `VisitCompleted` event on the `EventBus`; `MainFrame`
  invokes `completeVisit` which writes the draft, prescription, and event.
- `ConsultationService.revertConsultation(id)` removes a draft when a later step fails.
- These classes are implemented, unlike Member B's `people` and `scheduling` stubs.
