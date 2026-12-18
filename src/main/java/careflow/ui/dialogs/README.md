## Dev notes

This folder holds modal dialogs opened by screens. `PaymentDialog` is implemented by
Member D; the other dialogs are Member B stubs.

Files

- `PaymentDialog` (implemented): form for recording one payment against an invoice.
  It shows the outstanding balance (pre-filled into the amount field), takes amount,
  method (`CASH`, `CARD`, `INSURANCE`) and reference, then calls
  `PaymentService.pay(invoiceId, amount, method, reference)`. On refusal it stays open and
  shows the service message; on success it closes and exposes the recorded `Payment`.
- `BookingDialog` (stub B): patient/doctor/date and slot picker for booking an appointment.
- `DoctorFormDialog` (stub B): doctor fields, department combo, schedule editor and fee.
- `PatientFormDialog` (stub B): patient field form saved through `PatientService`.

for a payment attempt (`PaymentDialog`) this is how it works

```
   BillingPanel (selected invoice) -> new PaymentDialog(payments, invoice, pricing, clock)
                     |
        shows balance via PaymentService.balanceOf(invoiceId) / invoice.balance(pricing)
                     |
        user enters amount, method, reference -> Record
                     |
        PaymentService.pay(...) -> OperationResult<Payment>
                     |
         +-----------+-------------------------------+
         | failure                                   | success
         v                                           v
   stay open, show result.getMessage()        close dialog, expose getPayment()
   (OVERPAYMENT, DUPLICATE_REFERENCE, ...)    BillingPanel refreshes on PaymentReceived
```

Notes

- Dialogs only collect input and display results; validation and persistence live in the
  service layer.
- `PaymentDialog` is opened from `BillingPanel`; the other three dialogs will be opened
  from Member B's panels once implemented.
- `PaymentDialog` supports Enter/Escape style keyboard handling through standard Swing
  buttons and sets modality per dialog instance.
