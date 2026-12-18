package careflow.persistence;

// Converts doctor records (including their working schedule) to and from CSV rows (data/doctors.csv).

import careflow.domain.people.Doctor;
import careflow.domain.people.WorkingSchedule;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;

public class DoctorCsvSerializer implements Serializer<Doctor> {

    private static final String HEADER =
            "id,name,departmentId,specialty,fee,workingDays,startTime,slotMinutes,endTime,active";

    @Override
    public String header() {
        return HEADER;
    }

    @Override
    public String toRow(Doctor doctor) {
        WorkingSchedule schedule = doctor.getSchedule();

        return CsvFormat.encode(
                doctor.getId(),
                doctor.getName(),
                doctor.getDepartmentId(),
                doctor.getSpecialty(),
                doctor.getFee().toPlainString(),
                WorkingSchedule.formatDays(schedule.getDaysOfWeek()),
                schedule.getStartTime().toString(),
                Integer.toString(schedule.getSlotMinutes()),
                schedule.getEndTime().toString(),
                Boolean.toString(doctor.isActive())
        );
    }

    @Override
    public Doctor fromRow(String row) {
        List<String> fields = CsvFormat.decode(row);

        if (fields.size() != 10) {
            throw new IllegalArgumentException(
                    "Expected 10 doctor fields, got " + fields.size()
            );
        }

        WorkingSchedule schedule = new WorkingSchedule(
                WorkingSchedule.parseDays(fields.get(5)),
                LocalTime.parse(fields.get(6)),
                Integer.parseInt(fields.get(7)),
                LocalTime.parse(fields.get(8))
        );

        return new Doctor(
                fields.get(0),
                fields.get(1),
                fields.get(2),
                fields.get(3),
                new BigDecimal(fields.get(4)),
                schedule,
                parseBoolean(fields.get(9))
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
