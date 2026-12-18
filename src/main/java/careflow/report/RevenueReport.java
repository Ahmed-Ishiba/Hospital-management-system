package careflow.report;

import java.util.List;
import java.util.function.Supplier;

public final class RevenueReport extends ReportGenerator {

    public RevenueReport(Supplier<List<ReportRow>> dataSource) {
        super("Revenue Report", dataSource);
    }
}