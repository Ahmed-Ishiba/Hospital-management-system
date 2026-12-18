package careflow.persistence;

// Converts appointments (with their lifecycle state) to and from CSV rows (data/appointments.csv).

import careflow.domain.scheduling.Appointment;
import careflow.domain.scheduling.AppointmentState;
import careflow.domain.scheduling.TimeSlot;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

public class AppointmentCsvSerializer implements Serializer<Appointment> {

    private static final String HEADER =
            "id,patientId,doctorId,date,startTime,state,createdAt";

    @Override
    public String header() {
        return HEADER;
    }

    @Override
    public String toRow(Appointment appointment) {
        TimeSlot slot = appointment.getSlot();

        return CsvFormat.encode(
                appointment.getId(),
                appointment.getPatientId(),
                appointment.getDoctorId(),
                slot.getDate().toString(),
                slot.getStart().toString(),
                appointment.getStatus(),
                appointment.getCreatedAt().toString()
        );
    }

    @Override
    public Appointment fromRow(String row) {
        List<String> fields = CsvFormat.decode(row);

        if (fields.size() != 7) {
            throw new IllegalArgumentException(
                    "Expected 7 appointment fields, got " + fields.size()
            );
        }

        TimeSlot slot = new TimeSlot(
                fields.get(2),
                LocalDate.parse(fields.get(3)),
                LocalTime.parse(fields.get(4))
        );

        return new Appointment(
                fields.get(0),
                fields.get(1),
                fields.get(2),
                slot,
                AppointmentState.parse(fields.get(5)),
                LocalDateTime.parse(fields.get(6))
        );
    }
}
