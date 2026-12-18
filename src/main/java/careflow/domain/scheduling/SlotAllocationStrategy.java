/*
 * CareFlow - Smart Hospital Management System
 * OWNER: Member B - patients, doctors, departments and appointments
 *
 * SlotAllocationStrategy.java - pluggable rule that picks a free slot for a doctor's day.
 */
package careflow.domain.scheduling;

import careflow.domain.people.Doctor;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

public interface SlotAllocationStrategy {

    /**
     * Picks a start time from the doctor's schedule for that date that is not in taken.
     * Returns null when the day has no free slot left.
     */
    LocalTime choose(Doctor doctor, LocalDate date, Set<LocalTime> taken);
}
