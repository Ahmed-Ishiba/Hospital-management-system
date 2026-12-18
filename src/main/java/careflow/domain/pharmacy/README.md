## Dev notes

This folder is the pharmacy side of the system: the medicine catalogue (`Medication`),
what is on the shelf (`StockItem`), a prescription (`Prescription`) and its lines
(`PrescriptionItem`). The two events published from here are `PrescriptionDispensed`
and `StockLow`.

for the dispensing file (`DispensingService.dispense`) this is how it works

```
              dispense(prescriptionId, quantities)
                          |
                          v
                  find prescription ---- not found --------------> NOT_FOUND
                          |
                    isClosed()? ---- DISPENSED / REJECTED --------> INVALID_TRANSITION
                          |
                          v
          for each (medicationCode, units) in quantities
                          |
              +-----------+---------------------------------------------+
              |                                                         |
        line = prescription.findItem(code)                      units <= 0 ?
              |                                                         |
           null? ---> VALIDATION_FAILED                        INVALID_AMOUNT
              |
        line.remaining() == 0? ---> INVALID_TRANSITION
              |
        shelf = stock.findById(code) ---- null --------------> NOT_FOUND
              |
        needed = min(units, remaining)          <-- partial dispensing clamps here
              |
        shelf.available() < needed? ------------> STOCK_SHORT (nothing changed yet)
              |
              v
     second pass: line.dispense(needed) + shelf.take(needed)
              |
              +--> stock.save(shelf)          for each shelf touched
              +--> prescription.save(...)     <-- the commit point
              +--> publish PrescriptionDispensed
              +--> shelf.isLow() -> publish StockLow
              |
              v
      OperationResult.ok(prescription)   status: PARTIALLY_DISPENSED or DISPENSED
```

Notes

- `StockItem.take(n)` never lets the shelf go below zero, `receive(n)` adds a delivery.
- `Prescription.addItem` is allowed only while the prescription is `PENDING`.
- `Prescription.reject(reason)` is allowed only while `PENDING` and nothing was dispensed yet.
- `dispense()` returns the units actually handed out per medicine (after clamping), which is
  what `DispensingService` takes off the shelf and publishes in the event.
- `PharmacyPanel` only shows these objects and calls `DispensingService`; it contains no rules.
