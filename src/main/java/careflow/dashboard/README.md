## Dev notes

This folder holds the dashboard aggregation layer added with the platform/report work.
It collects metrics from registered providers, exposes recent activity from
`ActivityLog`, and reads a few well-known metric keys.

Files

- `MetricProvider`: interface with `Map<String, Object> getMetrics()`; each module can
  register a provider to contribute KPI values.
- `DashboardService`:
  - `registerProvider` / `unregisterProvider` manage the provider list;
  - `getMetrics()` merges every provider's non-null entries into one unmodifiable map;
  - `getRecentActivity(limit)` returns the latest `ActivityEntry` items;
  - `getTodaySchedule()`, `getLowStockItems()` and `getWeeklyRevenue()` read the metric
    keys `appointments.schedule`, `inventory.lowStock` and `revenue.weekly`, returning
    an empty list/map when the key is absent or has another type.

for building a dashboard snapshot (`DashboardService.getMetrics`) this is how it works

```
   module providers (MetricProvider) --registerProvider--> DashboardService
                                                               |
   getMetrics()                                                 |
        +--> provider.getMetrics() for each provider           |
        +--> skip null maps / null keys / null values          |
        +--> merge into LinkedHashMap (later providers overwrite) 
        +--> return unmodifiable Map<String, Object>           |
                                                               v
   getTodaySchedule / getLowStockItems / getWeeklyRevenue read the agreed keys
```

Notes

- Round 2's `MainFrame` currently renders the live dashboard through `ui.DashboardCard`
  using the services directly; `ui.screens.DashboardPanel` and this service layer are
  ready for the full dashboard screen once it is wired in.
- `DashboardService` is thread-safe: provider registration and `getMetrics()` are
  synchronized on the service instance.
- Keep metric keys consistent with the readers above (`appointments.schedule`,
  `inventory.lowStock`, `revenue.weekly`).
