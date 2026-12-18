package careflow.report;

import java.util.List;
import java.util.function.Supplier;

public final class DailyReport extends ReportGenerator {

    public DailyReport(Supplier<List<ReportRow>> dataSource) {
        super("Daily Appointments and Revenue", dataSource);
    }
}