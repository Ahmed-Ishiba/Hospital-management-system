## Dev notes

This folder holds the business entities and their own rules. Entities guard their own
invariants in constructors and mutators; services coordinate several entities.

- `domain/billing` (Member D): invoices, charge lines, payments and pricing decorators.
- `domain/pharmacy` (Member D): medication catalogue, stock, prescriptions and events.
- `domain/care` (Member C): consultations, medical records and queue entries/policies.
- `domain/people` (Member B): patients, doctors, departments and working schedules.
- `domain/scheduling` (Member B): time slots, appointments, slot allocation and the
  appointment state machine in `scheduling/states`.

Current status

```
implemented:  billing, pharmacy, care (consultations + queue)
stubs:        people, scheduling/states, scheduling (TODO for Member B)
```

Notes

- Each subpackage has its own README with its flow.
- Money is `BigDecimal` with scale 2; comparisons use `compareTo`.
- Domain objects are plain Java classes (no Swing, no file IO) so they can be tested
  directly and reused by services and CSV serializers.
