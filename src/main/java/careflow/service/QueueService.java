/*
 * QueueService.java - waiting queue for check-ins, optionally persisted in queue.csv.
 * checkIn() issues an entry id and token and refuses a second active entry for the same
 * appointment; it also moves a BOOKED appointment to CHECKED_IN when appointment
 * coordination is wired. callNext() returns the first waiting entry ordered by
 * QueuePriorityPolicy; markServed/markNoShow/closeByAppointment move entries to their
 * final status and persist through the injected repository.
 */
package careflow.service;

import careflow.domain.care.Priority;
import careflow.domain.care.PriorityThenArrivalPolicy;
import careflow.domain.care.QueueEntry;
import careflow.domain.care.QueuePriorityPolicy;
import careflow.domain.care.QueueStatus;
import careflow.domain.scheduling.Appointment;
import careflow.persistence.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class QueueService {

    private final QueuePriorityPolicy priorityPolicy;
    private final Repository<QueueEntry, String> repository;
    private final AppointmentService appointments;
    private final List<QueueEntry> entries = new ArrayList<>();
    private long nextArrivalSeq = 1;
    private int nextIdNumber = 1;
    private int nextTokenNumber = 1;

    public QueueService() {
        this(null, new PriorityThenArrivalPolicy(), null);
    }

    public QueueService(QueuePriorityPolicy priorityPolicy) {
        this(null, priorityPolicy, null);
    }

    public QueueService(Repository<QueueEntry, String> repository, QueuePriorityPolicy priorityPolicy) {
        this(repository, priorityPolicy, null);
    }

    public QueueService(Repository<QueueEntry, String> repository, QueuePriorityPolicy priorityPolicy,
            AppointmentService appointments) {
        this.priorityPolicy = Objects.requireNonNull(priorityPolicy, "priorityPolicy must not be null");
        this.repository = repository;
        this.appointments = appointments;
        loadExisting();
    }

    private void loadExisting() {
        if (repository == null) {
            return;
        }
        for (QueueEntry entry : repository.findAll()) {
            if (entry == null) {
                continue;
            }
            entries.add(entry);
            nextIdNumber = Math.max(nextIdNumber, suffixNumber(entry.getId(), "Q-") + 1);
            nextTokenNumber = Math.max(nextTokenNumber, suffixNumber(entry.getToken(), "T-") + 1);
            nextArrivalSeq = Math.max(nextArrivalSeq, entry.getArrivalSeq() + 1);
        }
    }

    private static int suffixNumber(String value, String prefix) {
        if (value == null || !value.startsWith(prefix)) {
            return 0;
        }
        try {
            return Integer.parseInt(value.substring(prefix.length()));
        } catch (NumberFormatException invalid) {
            return 0;
        }
    }

    public synchronized QueueEntry checkIn(String appointmentId, Priority priority) {
        if (appointmentId == null || appointmentId.isBlank()) {
            throw new IllegalArgumentException("appointmentId must not be blank");
        }
        Objects.requireNonNull(priority, "priority must not be null");

        String cleanAppointmentId = appointmentId.trim();

        for (QueueEntry existing : entries) {
            boolean sameAppointment = existing.getAppointmentId().equals(cleanAppointmentId);
            boolean activeInQueue = existing.getStatus() == QueueStatus.WAITING
                    || existing.getStatus() == QueueStatus.CALLED;
            if (sameAppointment && activeInQueue) {
                throw new IllegalStateException("ALREADY_CHECKED_IN: " + cleanAppointmentId);
            }
        }

        if (appointments != null) {
            Appointment appointment = appointments.find(cleanAppointmentId).orElse(null);
            if (appointment != null) {
                if (appointment.getStatus().equals("BOOKED")) {
                    appointments.checkIn(cleanAppointmentId);
                } else if (appointment.isTerminal()) {
                    throw new IllegalStateException(
                            "Appointment " + cleanAppointmentId + " is " + appointment.getStatus()
                                    + " and cannot be checked in.");
                }
            }
        }

        String id = "Q-" + (nextIdNumber++);
        String token = "T-" + String.format("%03d", nextTokenNumber++);
        long arrivalSeq = nextArrivalSeq++;

        QueueEntry entry = new QueueEntry(id, cleanAppointmentId, token, priority, arrivalSeq);
        entries.add(entry);
        persist(entry);
        return entry;
    }

    public synchronized QueueEntry callNext() {
        List<QueueEntry> orderedWaiting = waiting();
        if (orderedWaiting.isEmpty()) {
            return null;
        }
        QueueEntry nextEntry = orderedWaiting.get(0);
        nextEntry.markCalled();
        persist(nextEntry);
        return nextEntry;
    }

    public synchronized void markNoShow(String entryId) {
        QueueEntry target = requireEntry(entryId);
        target.markNoShow();
        persist(target);
        if (appointments != null) {
            appointments.markNoShow(target.getAppointmentId());
        }
    }

    public synchronized List<QueueEntry> waiting() {
        return priorityPolicy.order(new ArrayList<>(entries));
    }

    public synchronized List<QueueEntry> queueView() {
        return new ArrayList<>(entries);
    }

    private QueueEntry requireEntry(String entryId) {
        if (entryId == null || entryId.isBlank()) {
            throw new IllegalArgumentException("entryId must not be blank");
        }
        QueueEntry target = findById(entryId.trim());
        if (target == null) {
            throw new IllegalArgumentException("QueueEntry not found: " + entryId);
        }
        return target;
    }

    private QueueEntry findById(String entryId) {
        for (QueueEntry entry : entries) {
            if (entry.getId().equals(entryId)) {
                return entry;
            }
        }
        return null;
    }

    public synchronized void markServed(String entryId) {
        QueueEntry target = requireEntry(entryId);
        target.markServed();
        persist(target);
    }

    public synchronized void markServedByAppointment(String appointmentId) {
        if (appointmentId == null || appointmentId.isBlank()) {
            return;
        }
        String cleanId = appointmentId.trim();
        for (QueueEntry entry : entries) {
            if (entry.getAppointmentId().equals(cleanId)
                    && entry.getStatus() == QueueStatus.CALLED) {
                entry.markServed();
                persist(entry);
                return;
            }
        }
    }

    /** Closes any waiting or called queue entry for the appointment once its visit ends. */
    public synchronized void closeByAppointment(String appointmentId) {
        if (appointmentId == null || appointmentId.isBlank()) {
            return;
        }
        String cleanId = appointmentId.trim();
        for (QueueEntry entry : entries) {
            if (entry.getAppointmentId().equals(cleanId)
                    && (entry.getStatus() == QueueStatus.WAITING
                            || entry.getStatus() == QueueStatus.CALLED)) {
                entry.markServed();
                persist(entry);
            }
        }
    }

    private void persist(QueueEntry entry) {
        if (repository != null) {
            repository.save(entry);
        }
    }
}
