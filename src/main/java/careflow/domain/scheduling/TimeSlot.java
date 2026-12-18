/*
 * CareFlow - Smart Hospital Management System
 * OWNER: Member B - patients, doctors, departments and appointments
 *
 * TimeSlot.java - one doctor's bookable slot on a date at a start time.
 * The key ("doctorId|date|start") is the slot identity used for equality and hashing;
 * overlaps() reports whether two slots would occupy the same time.
 */
package careflow.domain.scheduling;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;

public final class TimeSlot {

    private final String doctorId;
    private final LocalDate date;
    private final LocalTime start;

    public TimeSlot(String doctorId, LocalDate date, LocalTime start) {
        if (doctorId == null || doctorId.isBlank()) {
            throw new IllegalArgumentException("doctorId must not be blank");
        }
        this.doctorId = doctorId.trim();
        this.date = Objects.requireNonNull(date, "date cannot be null");
        this.start = Objects.requireNonNull(start, "start cannot be null");
    }

    public String getDoctorId() {
        return doctorId;
    }

    public LocalDate getDate() {
        return date;
    }

    public LocalTime getStart() {
        return start;
    }

    public String key() {
        return doctorId + "|" + date + "|" + start;
    }

    /**
     * Two slots overlap when they belong to the same doctor on the same date at the
     * same start time. Slot durations come from the doctor's schedule, so equal start
     * on the same day is the only collision the slot value itself can detect.
     */
    public boolean overlaps(TimeSlot other) {
        if (other == null) {
            return false;
        }
        return doctorId.equals(other.doctorId)
                && date.equals(other.date)
                && start.equals(other.start);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof TimeSlot slot && key().equals(slot.key());
    }

    @Override
    public int hashCode() {
        return key().hashCode();
    }

    @Override
    public String toString() {
        return doctorId + " " + date + " " + start;
    }
}
