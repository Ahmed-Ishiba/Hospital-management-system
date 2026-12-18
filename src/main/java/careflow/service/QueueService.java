/*
 * QueueService.java - in-memory waiting queue for check-ins.
 * checkIn() issues an entry id and token and refuses a second active entry for the same
 * appointment; callNext() returns the first waiting entry ordered by QueuePriorityPolicy;
 * markServed/markNoShow move entries to their final status.
 */
package careflow.service;

import careflow.domain.care.Priority;
import careflow.domain.care.PriorityThenArrivalPolicy;
import careflow.domain.care.QueueEntry;
import careflow.domain.care.QueuePriorityPolicy;
import careflow.domain.care.QueueStatus;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class QueueService {

    private final QueuePriorityPolicy priorityPolicy;
    private final List<QueueEntry> entries = new ArrayList<>();
    private long nextArrivalSeq = 1;
    private int nextIdNumber = 1;
    private int nextTokenNumber = 1;

    public QueueService()
    {
        this(new PriorityThenArrivalPolicy());
    }

    public QueueService(QueuePriorityPolicy priorityPolicy)
    {
        this.priorityPolicy = Objects.requireNonNull(priorityPolicy, "priorityPolicy must not be null");
    }

    public QueueEntry checkIn(String appointmentId, Priority priority)
    {
        if (appointmentId == null || appointmentId.isBlank())
        {
            throw new IllegalArgumentException("appointmentId must not be blank");
        }
        Objects.requireNonNull(priority, "priority must not be null");

        String cleanAppointmentId = appointmentId.trim();

        for (QueueEntry existing : entries)
        {
            boolean sameAppointment = existing.getAppointmentId().equals(cleanAppointmentId);
            boolean activeInQueue = existing.getStatus() == QueueStatus.WAITING
                    || existing.getStatus() == QueueStatus.CALLED;
            if (sameAppointment && activeInQueue)
            {
                throw new IllegalStateException("ALREADY_CHECKED_IN: " + cleanAppointmentId);
            }
        }

        String id = "Q-" + (nextIdNumber++);
        String token = "T-" + String.format("%03d", nextTokenNumber++);
        long arrivalSeq = nextArrivalSeq++;

        QueueEntry entry = new QueueEntry(id, cleanAppointmentId, token, priority, arrivalSeq);
        entries.add(entry);
        return entry;
    }

    public QueueEntry callNext()
    {
        List<QueueEntry> orderedWaiting = waiting();
        if (orderedWaiting.isEmpty())
        {
            return null;
        }
        QueueEntry nextEntry = orderedWaiting.get(0);
        nextEntry.markCalled();
        return nextEntry;
    }

    public void markNoShow(String entryId)
    {
        if (entryId == null || entryId.isBlank())
        {
            throw new IllegalArgumentException("entryId must not be blank");
        }

        QueueEntry target = findById(entryId.trim());
        if (target == null)
        {
            throw new IllegalArgumentException("QueueEntry not found: " + entryId);
        }
        target.markNoShow();
    }

    public List<QueueEntry> waiting()
    {
        return priorityPolicy.order(entries);
    }

    public List<QueueEntry> queueView()
    {
        return new ArrayList<>(entries);
    }

    private QueueEntry findById(String entryId)
    {
        for (QueueEntry entry : entries)
        {
            if (entry.getId().equals(entryId))
            {
                return entry;
            }
        }
        return null;
    }

    public void markServed(String entryId)
    {
        if (entryId == null || entryId.isBlank())
        {
            throw new IllegalArgumentException("entryId must not be blank");
        }
        QueueEntry target = findById(entryId.trim());
        if (target == null)
        {
            throw new IllegalArgumentException("QueueEntry not found: " + entryId);
        }
        target.markServed();
    }

    public void markServedByAppointment(String appointmentId)
    {
        if (appointmentId == null || appointmentId.isBlank())
        {
            return;
        }
        String cleanId = appointmentId.trim();
        for (QueueEntry entry : entries)
        {
            if (entry.getAppointmentId().equals(cleanId)
                    && entry.getStatus() == QueueStatus.CALLED)
            {
                entry.markServed();
                return;
            }
        }
    }
}
