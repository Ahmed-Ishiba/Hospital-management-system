package careflow.report;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

public record ReportRow(
        LocalDate date,
        String category,
        String reference,
        String description,
        BigDecimal amount,
        String status) {

    public ReportRow {
        category = Objects.requireNonNullElse(category, "");
        reference = Objects.requireNonNullElse(reference, "");
        description = Objects.requireNonNullElse(description, "");
        status = Objects.requireNonNullElse(status, "");
        amount = amount == null ? BigDecimal.ZERO : amount;
    }

    public String valueOf(String field) {
        return switch (field.toLowerCase()) {
            case "date" -> date == null ? "" : date.toString();
            case "category" -> category;
            case "reference" -> reference;
            case "description" -> description;
            case "amount" -> amount.toPlainString();
            case "status" -> status;
            default -> throw new IllegalArgumentException(
                    "Unknown report sort field: " + field);
        };
    }
}