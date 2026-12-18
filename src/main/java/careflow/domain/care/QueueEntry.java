/*
 * QueueEntry.java - one patient's place in the waiting queue.
 * Records the appointment, queue token, priority, arrival order, status and how many
 * times the patient was called; markCalled, markServed and markNoShow guard transitions.
 */
package careflow.domain.care;

import java.util.Objects;

public class QueueEntry
{
    private final String id;
    private final String appointmentId;
    private final String token;
    private final Priority priority;
    private final long arrivalSeq;
    private QueueStatus status;
    private int callCount;

    public QueueEntry(String id, String appointmentId, String token, Priority priority, long arrivalSeq)
    {
        this(id, appointmentId, token, priority, arrivalSeq, QueueStatus.WAITING, 0);
    }

    /** Used when rehydrating a queue entry from queue.csv. */
    public QueueEntry(String id, String appointmentId, String token, Priority priority, long arrivalSeq,
            QueueStatus status, int callCount)
    {
        this.id = requireNonBlank(id, "id");
        this.appointmentId = requireNonBlank(appointmentId, "appointmentId");
        this.token = requireNonBlank(token, "token");
        this.priority = Objects.requireNonNull(priority, "priority must not be null");
        if (arrivalSeq < 0) {
            throw new IllegalArgumentException("arrivalSeq must be non-negative");
        }
        this.arrivalSeq = arrivalSeq;
        this.status = Objects.requireNonNull(status, "status must not be null");
        if (callCount < 0) {
            throw new IllegalArgumentException("callCount must be non-negative");
        }
        this.callCount = callCount;
    }

    public boolean isWaiting()
    {
        return status == QueueStatus.WAITING;
    }

    public void markCalled()
    {
        if (status != QueueStatus.WAITING && status != QueueStatus.CALLED) {
            throw new IllegalStateException("Cannot call entry in status: " + status);
        }
        this.status = QueueStatus.CALLED;
        this.callCount++;
    }

    public void markServed()
    {
        if (status == QueueStatus.NO_SHOW) {
            throw new IllegalStateException("Cannot serve a NO_SHOW entry");
        }
        this.status = QueueStatus.SERVED;
    }

    public void markNoShow()
    {
        if (status == QueueStatus.SERVED) {
            throw new IllegalStateException("Cannot mark a SERVED entry as NO_SHOW");
        }
        this.status = QueueStatus.NO_SHOW;
    }

    public String getId()
    {
        return id;
    }

    public String getAppointmentId()
    {
        return appointmentId;
    }

    public String getToken()
    {
        return token;
    }

    public Priority getPriority()
    {
        return priority;
    }

    public long getArrivalSeq()
    {
        return arrivalSeq;
    }

    public QueueStatus getStatus()
    {
        return status;
    }

    public int getCallCount()
    {
        return callCount;
    }

    private static String requireNonBlank(String value, String field)
    {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value;
    }
}
