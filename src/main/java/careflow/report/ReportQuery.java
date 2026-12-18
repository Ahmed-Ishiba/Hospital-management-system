package careflow.report;

import java.time.LocalDate;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public final class ReportQuery {

    private final LocalDate startDate;
    private final LocalDate endDate;
    private final Map<String, String> filters;
    private final String sortField;
    private final boolean ascending;

    public ReportQuery(
            LocalDate startDate,
            LocalDate endDate,
            Map<String, String> filters,
            String sortField,
            boolean ascending) {

        this.startDate = Objects.requireNonNull(startDate, "startDate");
        this.endDate = Objects.requireNonNull(endDate, "endDate");

        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException(
                    "End date cannot be before start date.");
        }

        this.filters = filters == null
                ? Collections.emptyMap()
                : Collections.unmodifiableMap(
                        new LinkedHashMap<>(filters));

        this.sortField = sortField == null || sortField.isBlank()
                ? "date"
                : sortField;

        this.ascending = ascending;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public Map<String, String> getFilters() {
        return filters;
    }

    public String getSortField() {
        return sortField;
    }

    public boolean isAscending() {
        return ascending;
    }
}