package careflow.persistence;

import careflow.domain.pharmacy.Prescription;
import careflow.domain.pharmacy.PrescriptionItem;

import java.util.ArrayList;
import java.util.List;

public class PrescriptionCsvSerializer implements Serializer<Prescription> {

    private static final String HEADER =
            "id,appointmentId,patientId,status,rejectReason,itemCount";

    @Override
    public String header() {
        return HEADER;
    }

    @Override
    public String toRow(Prescription prescription) {
        // We'll store items in a separate file (prescription_items.csv)
        // Here we just store the prescription header with item count
        return CsvFormat.encode(
                prescription.getId(),
                prescription.getAppointmentId(),
                prescription.getPatientId(),
                prescription.getStatus().name(),
                prescription.getRejectReason() == null ? "" : prescription.getRejectReason(),
                Integer.toString(prescription.getItems().size())
        );
    }

    @Override
    public Prescription fromRow(String row) {
        List<String> fields = CsvFormat.decode(row);

        if (fields.size() != 6) {
            throw new IllegalArgumentException(
                    "Expected 6 prescription fields, got " + fields.size()
            );
        }

        // Items will be loaded separately from prescription_items.csv
        return new Prescription(
                fields.get(0),
                fields.get(1),
                fields.get(2),
                Prescription.Status.valueOf(fields.get(3)),
                fields.get(4).isEmpty() ? null : fields.get(4),
                new ArrayList<>()
        );
    }
}