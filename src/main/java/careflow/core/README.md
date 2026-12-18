## Dev notes

This folder contains the cross-cutting building blocks every other package depends on.
It has no business rules of its own.

- `core.validation`: `OperationResult<T>` and `ResultCode`, the standard way an operation
  reports success or a user-fixable refusal.
- `core.exception`: the exception hierarchy for broken invariants and infrastructure
  failures (`HospitalException`, `PersistenceException`, `DataCorruptionException`,
  `NotAuthorizedException`).
- `core.util`: `Identifiable`, the small contract for entities with a stable string id.

```
              service / UI / repository
                        |
          expected refusal? -----> OperationResult.failure(code, message)
                        |
          broken invariant / IO? -> exception (HospitalException family)
```

Notes

- Services return `OperationResult` for cases the user can correct (invalid input, not
  found, insufficient stock, overpayment, duplicate reference, discount limit, ...).
- Exceptions mean the caller or environment is wrong (null guards, corrupted CSV rows,
  failed file writes, unauthorized session), not a normal business outcome.
- Both navigation styles are supported by the result class: `isSuccessful()/getData()/
  getMessage()` and record-like `ok()/code()/message()/value()`.
