package careflow.dashboard;

// Contract implemented by each module to expose its dashboard metrics.

import java.util.Map;

public interface MetricProvider {

    Map<String, Object> getMetrics();
}