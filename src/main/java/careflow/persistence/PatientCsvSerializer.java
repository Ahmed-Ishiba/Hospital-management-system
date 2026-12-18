package careflow.persistence;

// Converts patient records to and from CSV rows (data/patients.csv).

import careflow.domain.people.Patient;

import java.time.LocalDate;
import java.util.List;

public class PatientCsvSerializer implements Serializer<Patient> {

    private static final String HEADER =
            "id,name,phone,birthDate,address,emergencyContact,active";

    @Override
    public String header() {
        return HEADER;
    }

    @Override
    public String toRow(Patient patient) {
        return CsvFormat.encode(
                patient.getId(),
                patient.getName(),
                patient.getPhone(),
                patient.getBirthDate().toString(),
                patient.getAddress(),
                patient.getEmergencyContact(),
                Boolean.toString(patient.isActive())
        );
    }

    @Override
    public Patient fromRow(String row) {
        List<String> fields = CsvFormat.decode(row);

        if (fields.size() != 7) {
            throw new IllegalArgumentException(
                    "Expected 7 patient fields, got " + fields.size()
            );
        }

        return new Patient(
                fields.get(0),
                fields.get(1),
                fields.get(2),
                LocalDate.parse(fields.get(3)),
                fields.get(4),
                fields.get(5),
                parseBoolean(fields.get(6))
        );
    }

    private static boolean parseBoolean(String value) {
        if (!"true".equalsIgnoreCase(value)
                && !"false".equalsIgnoreCase(value)) {
            throw new IllegalArgumentException(
                    "Invalid active value: " + value
            );
        }

        return Boolean.parseBoolean(value);
    }
}
