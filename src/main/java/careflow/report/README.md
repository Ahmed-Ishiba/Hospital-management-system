## Dev notes

This folder is Member A's reporting module. **Current status: stub files with `TODO(A)`
specifications only**; `MainFrame` shows a placeholder for the Reports screen.

Planned design

- `ReportGenerator`: template method `generate(ReportQuery)` that calls `collect()`,
  `filter()`, `format()` and `render()` in fixed order, with shared helpers for money and
  dates.
- `DailyReport`: one day of appointments and revenue (overrides collect/filter/format).
- `RevenueReport`: revenue per doctor and per department over a date range.
- `StockReport`: stock levels and low-stock items.

Planned flow

```
ReportsPanel --(report type, date range)--> ReportGenerator.generate(query)
                                                   |
                                        collect() -> filter() -> format() -> render()
                                                   |
                                                   v
                                        table in ReportsPanel / CSV export
```

Notes

- Subclasses only supply the data selection/formatting; the algorithm stays in the base
  class.
- `ReportsPanel`, `DailyReport`, `RevenueReport`, `StockReport` and `ReportGenerator` are
  all still TODO stubs, so no report screen is wired into the running app yet.
- The data these reports will read (appointments, payments/invoices, stock) comes from
  repositories and services already present in the project.
