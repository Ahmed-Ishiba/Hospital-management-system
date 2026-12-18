## Dev notes

This folder standardises the outcome of an operation so callers can branch on a result
instead of catching exceptions for normal refusals.

`ResultCode` values group into:

```
success:      SUCCESS
input/rules:  VALIDATION_ERROR, INVALID_AMOUNT, INVALID_TRANSITION
access:       UNAUTHORIZED, NOT_AUTHORIZED
lookup/state: NOT_FOUND, ALREADY_EXISTS, INVOICE_PAID
storage:      PERSISTENCE_ERROR, INTERNAL_ERROR
pharmacy:     NOT_SUFFICIENT_STOCK, STOCK_SHORT
billing:      OVERPAYMENT, DUPLICATE_REFERENCE, DISCOUNT_LIMIT
```

for the result object (`OperationResult`) this is how it works

```
          service checks input / state / balance
                        |
             +----------+-----------+
             |                      |
          accepted               refused
             |                      |
             v                      v
  OperationResult.success(value, msg)   OperationResult.failure(code, msg)
             |                      |
      ok=true, code=SUCCESS    ok=false, value=null
             |                      |
      isSuccessful() == true   isSuccessful() == false,
                               getMessage() explains why
```

Notes

- `success` carries the saved/affected entity and a short message; `failure` carries the
  `ResultCode` and a message ready for a dialog.
- Services catch domain exceptions (for example `DiscountLimitException`, illegal state
  transitions on prescriptions/invoices) and convert them to matching `ResultCode`s.
- UI code uses `isSuccessful()` and `getData()` / `getMessage()`; tests and newer code
  can use the shorthand `ok()`, `code()`, `message()`, `value()`.
