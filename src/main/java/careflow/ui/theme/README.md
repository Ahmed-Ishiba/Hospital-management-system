## Dev notes

This folder holds the shared look-and-feel definitions (Member A).
**Current status: stub file with a `TODO(A)` specification only.**

Planned contents of `Theme`

- colour, font and spacing constants;
- factory methods for primary/secondary buttons, cards, section headers and empty states;
- one place to change the appearance of every screen.

Notes

- The implemented screens (`MainFrame`, `LoginFrame`, `DashboardCard`, `PharmacyPanel`,
  `BillingPanel`, `QueuePanel`, `ConsultationPanel`, `PaymentDialog`) currently define
  their own local colours/fonts/borders so the app runs before `Theme` exists.
- When `Theme` is implemented it can centralize those constants and factory methods
  without changing the ownership rules in screens.
