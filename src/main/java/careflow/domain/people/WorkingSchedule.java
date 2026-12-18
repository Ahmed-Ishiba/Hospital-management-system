/*
 * CareFlow - Smart Hospital Management System
 * OWNER: Member B - patients, doctors, departments and appointments
 *
 * WorkingSchedule.java - a doctor's recurring weekly working hours.
 * Holds the working days, day start, slot length and day end; slotsOn(date) expands
 * a working day into the start time of every bookable slot. Invalid ranges are refused.
 */
package careflow.domain.people;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

public class WorkingSchedule {

    private final Set<DayOfWeek> daysOfWeek;
    private final LocalTime startTime;
    private final int slotMinutes;
    private final LocalTime endTime;

    public WorkingSchedule(Set<DayOfWeek> daysOfWeek, LocalTime startTime,
            int slotMinutes, LocalTime endTime) {
        if (daysOfWeek == null) {
            throw new IllegalArgumentException("working days cannot be null");
        }
        this.daysOfWeek = Collections.unmodifiableSet(EnumSet.copyOf(daysOfWeek));
        this.startTime = Objects.requireNonNull(startTime, "startTime cannot be null");
        this.slotMinutes = slotMinutes;
        this.endTime = Objects.requireNonNull(endTime, "endTime cannot be null");
        validate();
    }

    public Set<DayOfWeek> getDaysOfWeek() {
        return daysOfWeek;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public int getSlotMinutes() {
        return slotMinutes;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    /** Refuses a zero/negative slot length or a day that ends before it starts. */
    public void validate() {
        if (slotMinutes <= 0) {
            throw new IllegalArgumentException("slotMinutes must be positive");
        }
        if (!endTime.isAfter(startTime)) {
            throw new IllegalArgumentException("endTime must be after startTime");
        }
        if (startTime.plusMinutes(slotMinutes).isAfter(endTime)) {
            throw new IllegalArgumentException("schedule cannot fit a single slot");
        }
    }

    public boolean isWorkingDay(LocalDate date) {
        if (date == null) {
            return false;
        }
        return daysOfWeek.contains(date.getDayOfWeek());
    }

    /** The start time of every slot on that date; empty when the doctor does not work. */
    public List<LocalTime> slotsOn(LocalDate date) {
        if (date == null) {
            throw new IllegalArgumentException("date cannot be null");
        }
        if (!isWorkingDay(date)) {
            return List.of();
        }
        List<LocalTime> slots = new ArrayList<>();
        LocalTime slot = startTime;
        while (!slot.plusMinutes(slotMinutes).isAfter(endTime)) {
            slots.add(slot);
            slot = slot.plusMinutes(slotMinutes);
        }
        return slots;
    }

    /** Parses "SUNDAY|MONDAY|..." as stored in doctors.csv. */
    public static Set<DayOfWeek> parseDays(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("working days cannot be empty");
        }
        Set<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
        for (String token : raw.split("\\|")) {
            String cleaned = token.trim().toUpperCase(Locale.ROOT);
            if (!cleaned.isEmpty()) {
                try {
                    days.add(DayOfWeek.valueOf(cleaned));
                } catch (IllegalArgumentException invalid) {
                    throw new IllegalArgumentException("Unknown working day: " + token);
                }
            }
        }
        if (days.isEmpty()) {
            throw new IllegalArgumentException("working days cannot be empty");
        }
        return days;
    }

    /** Formats working days for doctors.csv using the pipe separator. */
    public static String formatDays(Set<DayOfWeek> days) {
        if (days == null || days.isEmpty()) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        for (DayOfWeek day : EnumSet.copyOf(days)) {
            if (!builder.isEmpty()) {
                builder.append('|');
            }
            builder.append(day.name());
        }
        return builder.toString();
    }
}
