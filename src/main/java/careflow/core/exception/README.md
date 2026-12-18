## Dev notes

This folder holds the exception hierarchy used when an invariant is broken or storage
fails. Normal business refusals use `OperationResult` instead.

```
RuntimeException
       |
 HospitalException
       |                     \
NotAuthorizedException     PersistenceException
                                   |
                          DataCorruptionException (carries lineNumber)
```

- `HospitalException` is the base for expected infrastructure/application failures.
- `PersistenceException` wraps CSV read/write failures; it replaced the misspelled
  `PersistanceException` so imports match the rest of the project.
- `DataCorruptionException` is thrown by `FileRepository.load()` when the header does not
  match or a row cannot be parsed; it keeps the 1-based line number for diagnostics.
- `NotAuthorizedException` represents an action refused because the current user lacks
  permission.

Notes

- Messages are meant to be readable by developers and tests; the UI shows
  `OperationResult.getMessage()` for refusals and catches runtime failures where needed.
- File operations in `CsvStorageAdapter` and `IdGenerator` wrap `IOException` in
  `PersistenceException` so callers only deal with unchecked exceptions.
