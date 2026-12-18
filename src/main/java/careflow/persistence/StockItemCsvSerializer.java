package careflow.persistence;

import careflow.domain.pharmacy.StockItem;
import java.util.List;

public class StockItemCsvSerializer implements Serializer<StockItem> {

    private static final String HEADER =
            "medicationCode,quantity,reorderLevel";

    @Override
    public String header() {
        return HEADER;
    }

    @Override
    public String toRow(StockItem item) {
        return CsvFormat.encode(
                item.getMedicationCode(),
                Integer.toString(item.getQuantity()),
                Integer.toString(item.getReorderLevel())
        );
    }

    @Override
    public StockItem fromRow(String row) {
        List<String> fields = CsvFormat.decode(row);

        if (fields.size() != 3) {
            throw new IllegalArgumentException(
                    "Expected 3 stock item fields, got " + fields.size()
            );
        }

        return new StockItem(
                fields.get(0),
                Integer.parseInt(fields.get(1)),
                Integer.parseInt(fields.get(2))
        );
    }
}