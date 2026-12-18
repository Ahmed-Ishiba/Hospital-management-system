package careflow.report;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

public abstract class ReportGenerator {

    private final String title;
    private final Supplier<List<ReportRow>> dataSource;

    protected ReportGenerator(
            String title,
            Supplier<List<ReportRow>> dataSource) {

        this.title = Objects.requireNonNull(title);
        this.dataSource = Objects.requireNonNull(dataSource);
    }

    /*
     * Template Method:
     * collect -> filter -> sort -> format -> render
     */
    public final ReportResult generate(ReportQuery query) {

        Objects.requireNonNull(query, "query");

        List<ReportRow> rows = collect();
        rows = filter(rows, query);
        rows = sort(rows, query);
        List<String> columns = format();

        return render(rows, columns);
    }

    protected List<ReportRow> collect() {
        List<ReportRow> supplied = dataSource.get();

        if (supplied == null) {
            return new ArrayList<>();
        }

        return new ArrayList<>(supplied);
    }

    protected List<ReportRow> filter(
            List<ReportRow> rows,
            ReportQuery query) {

        return rows.stream()
                .filter(row -> {
                    if (row.date() == null) {
                        return true;
                    }

                    return !row.date().isBefore(query.getStartDate())
                            && !row.date().isAfter(query.getEndDate());
                })
                .filter(row -> matchesFilters(row, query.getFilters()))
                .toList();
    }

    private boolean matchesFilters(
            ReportRow row,
            Map<String, String> filters) {

        for (Map.Entry<String, String> entry : filters.entrySet()) {

            String expected = entry.getValue();

            if (expected == null || expected.isBlank()) {
                continue;
            }

            String actual;

            try {
                actual = row.valueOf(entry.getKey());
            } catch (IllegalArgumentException exception) {
                continue;
            }

            if (!actual.toLowerCase(Locale.ROOT)
                    .contains(expected.toLowerCase(Locale.ROOT))) {
                return false;
            }
        }

        return true;
    }

    protected List<ReportRow> sort(List<ReportRow> rows,ReportQuery query) {

        Comparator<ReportRow> comparator;

        if (query.getSortField().equalsIgnoreCase("amount")) {

            comparator = Comparator.comparing(ReportRow::amount);

        } else if (query.getSortField().equalsIgnoreCase("date")) {

            comparator = Comparator.comparing(ReportRow::date,Comparator.nullsLast(Comparator.naturalOrder()));

        } else {
            comparator = Comparator.comparing(row -> row.valueOf(query.getSortField()),String.CASE_INSENSITIVE_ORDER);
        }
        if (!query.isAscending()) {comparator = comparator.reversed();}

        return rows.stream().sorted(comparator).toList();
    }
    protected List<String> format() {
        return List.of(
                "Date",
                "Category",
                "Reference",
                "Description",
                "Amount",
                "Status");
    }

    protected ReportResult render(
            List<ReportRow> rows,
            List<String> columns) {

        return new ReportResult(title, columns, rows);
    }

    public final String getTitle() {
        return title;
    }

    public final void exportCsv(
            ReportResult result,
            Path destination) throws IOException {

        Objects.requireNonNull(result, "result");
        Objects.requireNonNull(destination, "destination");

        Path parent = destination.toAbsolutePath().getParent();

        if (parent != null) {
            Files.createDirectories(parent);
        }

        try (BufferedWriter writer = Files.newBufferedWriter(
                destination,
                StandardCharsets.UTF_8)) {

            writeCsvRow(writer, result.getColumns());

            for (ReportRow row : result.getRows()) {
                writeCsvRow(writer, List.of(
                        row.date() == null ? "" : row.date().toString(),
                        row.category(),
                        row.reference(),
                        row.description(),
                        row.amount().toPlainString(),
                        row.status()));
            }
        }
    }

    private void writeCsvRow(
            BufferedWriter writer,
            List<String> values) throws IOException {

        for (int i = 0; i < values.size(); i++) {

            if (i > 0) {
                writer.write(',');
            }

            String value = values.get(i) == null ? "" : values.get(i);

            writer.write("\"");
            writer.write(value.replace("\"", "\"\""));
            writer.write("\"");
        }

        writer.newLine();
    }
}