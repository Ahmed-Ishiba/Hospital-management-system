package careflow.dashboard;

// Combines metrics from the system modules into one dashboard snapshot.

import careflow.platform.ActivityEntry;
import careflow.platform.ActivityLog;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class DashboardService {

    private final List<MetricProvider> providers = new ArrayList<>();
    private final ActivityLog activityLog;

    public DashboardService(ActivityLog activityLog) {
        this.activityLog = Objects.requireNonNull(
                activityLog,
                "activityLog"
        );
    }

    public synchronized void registerProvider(MetricProvider provider) {
        Objects.requireNonNull(provider, "provider");

        if (!providers.contains(provider)) {
            providers.add(provider);
        }
    }

    public synchronized void unregisterProvider(MetricProvider provider) {
        providers.remove(provider);
    }

    public synchronized Map<String, Object> getMetrics() {
        Map<String, Object> combined = new LinkedHashMap<>();

        for (MetricProvider provider : providers) {
            Map<String, Object> metrics = provider.getMetrics();

            if (metrics == null) {
                continue;
            }

            for (Map.Entry<String, Object> entry : metrics.entrySet()) {
                if (entry.getKey() != null && entry.getValue() != null) {
                    combined.put(entry.getKey(), entry.getValue());
                }
            }
        }

        return Collections.unmodifiableMap(combined);
    }

    public List<ActivityEntry> getRecentActivity(int limit) {
        return activityLog.recent(limit);
    }

    public List<?> getTodaySchedule() {
        Object value = getMetrics().get("appointments.schedule");

        if (value instanceof List<?> list) {
            return list;
        }

        return List.of();
    }

    public List<?> getLowStockItems() {
        Object value = getMetrics().get("inventory.lowStock");

        if (value instanceof List<?> list) {
            return list;
        }

        return List.of();
    }

    public Map<?, ?> getWeeklyRevenue() {
        Object value = getMetrics().get("revenue.weekly");

        if (value instanceof Map<?, ?> map) {
            return map;
        }

        return Map.of();
    }
}