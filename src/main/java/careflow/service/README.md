## Dev notes

This folder contains the application services that coordinate domain objects,
repositories, validation and events. Screens call services; services never call screens.

Files and status

- `DispensingService` (D, implemented): `dispense(prescriptionId, quantities)` checks every
  line against stock first, then applies units and saves stock/prescription; publishes
  `PrescriptionDispensed` and `StockLow`. `reject(prescriptionId, reason)` refuses a
  pending prescription; `open()` lists unfilled prescriptions. Returns `OperationResult`.
- `PaymentService` (D, implemented): `pay(invoiceId, amount, method, reference)` validates
  input, duplicate references, balance and overpayment, records the payment, saves
  `Payment` then `Invoice`, and publishes `PaymentReceived`. Also exposes `balanceOf`,
  `paymentsOf` and `open()`. Returns `OperationResult`.
- `QueueService` (C, implemented): in-memory check-in queue. `checkIn` issues `Q-n` and
  `T-nnn` tokens, `waiting()` orders via `QueuePriorityPolicy`, `callNext()` calls the
  first waiting entry, `markServed`/`markNoShow` finish entries.
- `ConsultationService` (C, implemented): in-memory consultations. `start` opens `C-n`,
  saves symptoms/vitals/tests/diagnosis, `complete` requires a diagnosis and files the
  visit into `MedicalRecord`, `history(patientId)` returns newest first,
  `revertConsultation(id)` rolls back a failed completion.
- `AppointmentService` (B, stub TODO): book/reschedule/cancel/freeSlots/appointmentsOn.
- `PatientService` (B, stub TODO): register/update/deactivate/find/search.
- `ConsultationFacade` (C, stub TODO): full visit transaction across consultation,
  prescription, appointment and queue.
- `service/validation/` holds the validation chain handlers (see its own README).

for a service call (`PaymentService.pay`) this is how it works

```
   BillingPanel -> PaymentDialog -> PaymentService.pay(invoiceId, amount, method, ref)
          |
     input checks (id, amount > 0, method, reference for non-cash)
          |
     invoice found? -- no --> failure(NOT_FOUND)
     invoice closed? -- yes -> failure(INVOICE_PAID)
     reference reused? -- yes -> failure(DUPLICATE_REFERENCE)
     balance: invoice.balance(pricing) -- DiscountLimitException --> failure(DISCOUNT_LIMIT)
     amount > balance? -- yes -> failure(OVERPAYMENT)
          |
     new Payment(ids.next("PAY"), ..., clock.now())
     invoice.recordPayment(payment, pricing)
     payments.save(payment) -> invoices.save(invoice)
     events.publish(PaymentReceived)
          |
          v
     OperationResult.success(payment, ...)
```

Notes

- Refusals the cashier or pharmacist can fix come back as `OperationResult` with a
  `ResultCode`; invariants (nulls, bad arguments) throw.
- `DispensingService` and `PaymentService` persist through injected `Repository` objects;
  `QueueService` and `ConsultationService` currently keep state in memory only.
- `CareFlowApp` injects `Clock`, `EventBus`, `IdGenerator`, pricing and repositories, so
  services have no hard-coded dependencies on concrete persistence.
