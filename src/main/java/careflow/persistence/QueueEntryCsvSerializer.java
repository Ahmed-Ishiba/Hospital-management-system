package careflow.persistence;

// Converts queue entries to and from CSV rows (data/queue.csv).

import careflow.domain.care.Priority;
import careflow.domain.care.QueueEntry;
import careflow.domain.care.QueueStatus;

import java.util.List;

public class QueueEntryCsvSerializer implements Serializer<QueueEntry> {

    private static final String HEADER =
            "id,appointmentId,token,priority,arrivalSeq,status,callCount";

    @Override
    public String header() {
        return HEADER;
    }

    @Override
    public String toRow(QueueEntry entry) {
        return CsvFormat.encode(
                entry.getId(),
                entry.getAppointmentId(),
                entry.getToken(),
                entry.getPriority().name(),
                Long.toString(entry.getArrivalSeq()),
                entry.getStatus().name(),
                Integer.toString(entry.getCallCount()));
    }

    @Override
    public QueueEntry fromRow(String row) {
        List<String> fields = CsvFormat.decode(row);

        if (fields.size() != 7) {
            throw new IllegalArgumentException(
                    "Expected 7 queue fields, got " + fields.size());
        }

        return new QueueEntry(
                fields.get(0),
                fields.get(1),
                fields.get(2),
                Priority.valueOf(fields.get(3).trim()),
                Long.parseLong(fields.get(4).trim()),
                QueueStatus.valueOf(fields.get(5).trim()),
                Integer.parseInt(fields.get(6).trim()));
    }
}
