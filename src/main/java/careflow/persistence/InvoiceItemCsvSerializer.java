package careflow.persistence;

import careflow.domain.billing.InvoiceItem;
import java.math.BigDecimal;
import java.util.List;

public class InvoiceItemCsvSerializer implements Serializer<InvoiceItem> {

    private static final String HEADER =
            "invoiceId,description,quantity,unitPrice";

    @Override
    public String header() {
        return HEADER;
    }

    @Override
    public String toRow(InvoiceItem item) {
        return CsvFormat.encode(
                item.getDescription(),
                Integer.toString(item.getQuantity()),
                item.getUnitPrice().toPlainString()
        );
    }

    @Override
    public InvoiceItem fromRow(String row) {
        List<String> fields = CsvFormat.decode(row);

        if (fields.size() != 4) {
            throw new IllegalArgumentException(
                    "Expected 4 invoice item fields, got " + fields.size()
            );
        }

        return new InvoiceItem(
                fields.get(0),
                Integer.parseInt(fields.get(1)),
                new BigDecimal(fields.get(2))
        );
    }
}