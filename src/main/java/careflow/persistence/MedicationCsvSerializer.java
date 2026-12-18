package careflow.persistence;

import careflow.domain.pharmacy.Medication;
import java.math.BigDecimal;
import java.util.List;

public class MedicationCsvSerializer implements Serializer<Medication> {

    private static final String HEADER =
            "code,name,form,strength,unitPrice,active";

    @Override
    public String header() {
        return HEADER;
    }

    @Override
    public String toRow(Medication medication) {
        return CsvFormat.encode(
                medication.getCode(),
                medication.getName(),
                medication.getForm(),
                medication.getStrength(),
                medication.getUnitPrice().toPlainString(),
                Boolean.toString(medication.isActive())
        );
    }

    @Override
    public Medication fromRow(String row) {
        List<String> fields = CsvFormat.decode(row);

        if (fields.size() != 6) {
            throw new IllegalArgumentException(
                    "Expected 6 medication fields, got " + fields.size()
            );
        }

        return new Medication(
                fields.get(0),
                fields.get(1),
                fields.get(2),
                fields.get(3),
                new BigDecimal(fields.get(4))
        );
    }
}