package careflow.persistence;

import careflow.domain.pharmacy.PrescriptionItem;
import java.util.List;

public class PrescriptionItemCsvSerializer implements Serializer<PrescriptionItem> {

    private static final String HEADER =
            "medicationCode,requested,dispensed";

    @Override
    public String header() {
        return HEADER;
    }

    @Override
    public String toRow(PrescriptionItem item) {
        return CsvFormat.encode(
                item.getMedicationCode(),
                Integer.toString(item.getRequested()),
                Integer.toString(item.getDispensed())
        );
    }

    @Override
    public PrescriptionItem fromRow(String row) {
        List<String> fields = CsvFormat.decode(row);

        if (fields.size() != 3) {
            throw new IllegalArgumentException(
                    "Expected 3 prescription item fields, got " + fields.size()
            );
        }

        return new PrescriptionItem(
                fields.get(0),
                Integer.parseInt(fields.get(1)),
                Integer.parseInt(fields.get(2))
        );
    }
}