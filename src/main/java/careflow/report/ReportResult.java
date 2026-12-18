package careflow.report;

import java.util.List;
import java.util.Objects;

public final class ReportResult {

    private final String title;
    private final List<String> columns;
    private final List<ReportRow> rows;

    public ReportResult(
            String title,
            List<String> columns,
            List<ReportRow> rows) {

        this.title = Objects.requireNonNull(title);
        this.columns = List.copyOf(columns);
        this.rows = List.copyOf(rows);
    }

    public String getTitle() {
        return title;
    }

    public List<String> getColumns() {
        return columns;
    }

    public List<ReportRow> getRows() {
        return rows;
    }
}