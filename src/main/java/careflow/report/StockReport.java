package careflow.report;

import java.util.List;
import java.util.function.Supplier;

public final class StockReport extends ReportGenerator {

    public StockReport(Supplier<List<ReportRow>> dataSource) {
        super("Inventory and Stock Report", dataSource);
    }

    /*
     * Stock levels describe the current state of inventory.
     * They are not historical transactions, so date filtering
     * is not applied to these rows.
     */
    @Override
    protected List<ReportRow> filter(
            List<ReportRow> rows,
            ReportQuery query) {

        return rows.stream()
                .filter(row -> matchesStockFilters(row, query))
                .toList();
    }

    private boolean matchesStockFilters(
            ReportRow row,
            ReportQuery query) {

        for (var filter : query.getFilters().entrySet()) {

            String expected = filter.getValue();

            if (expected == null || expected.isBlank()) {
                continue;
            }

            String actual;

            try {
                actual = row.valueOf(filter.getKey());
            } catch (IllegalArgumentException exception) {
                continue;
            }

            if (!actual.toLowerCase().contains(
                    expected.toLowerCase())) {
                return false;
            }
        }

        return true;
    }
}