## Dev notes

This folder contains small shared abstractions that do not belong to any single module.

`Identifiable` is a one-method interface:

```java
public interface Identifiable {
    String getId();
}
```

It documents that an entity exposes a stable string identifier that repositories and
services can use as a map key or for lookups.

Notes

- Most entities (for example `User`, `Prescription`, `Invoice`) expose `getId()` directly;
  the interface is available for generic helpers that only need identity.
- No exceptions or business rules live here.
