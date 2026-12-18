package careflow.persistence;

import careflow.domain.billing.Invoice;
import careflow.domain.billing.InvoiceItem;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class InvoiceCsvSerializer implements Serializer<Invoice> {

    private static final String HEADER =
            "id,patientId,status,createdAt,itemCount";

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    @Override
    public String header() {
        return HEADER;
    }

    @Override
    public String toRow(Invoice invoice) {
        return CsvFormat.encode(
                invoice.getId(),
                invoice.getPatientId(),
                invoice.getStatus().name(),
                invoice.getCreatedAt().format(FORMATTER),
                Integer.toString(invoice.getItems().size())
        );
    }

    @Override
    public Invoice fromRow(String row) {
        List<String> fields = CsvFormat.decode(row);

        if (fields.size() != 5) {
            throw new IllegalArgumentException(
                    "Expected 5 invoice fields, got " + fields.size()
            );
        }

        // Items will be loaded separately from invoice_items.csv
        return new Invoice(
                fields.get(0),
                fields.get(1),
                Invoice.Status.valueOf(fields.get(2)),
                LocalDateTime.parse(fields.get(3), FORMATTER),
                new ArrayList<>(),
                new ArrayList<>()
        );
    }
}