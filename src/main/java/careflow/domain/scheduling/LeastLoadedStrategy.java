/*
 * CareFlow - Smart Hospital Management System
 * OWNER: Member B - patients, doctors, departments and appointments
 *
 * LeastLoadedStrategy.java - default allocation: the earliest free slot of the day.
 */
package careflow.domain.scheduling;

import careflow.domain.people.Doctor;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;
import java.util.Set;

public final class LeastLoadedStrategy implements SlotAllocationStrategy {

    @Override
    public LocalTime choose(Doctor doctor, LocalDate date, Set<LocalTime> taken) {
        Objects.requireNonNull(doctor, "doctor cannot be null");
        Objects.requireNonNull(date, "date cannot be null");
        Set<LocalTime> busy = taken == null ? Set.of() : taken;
        for (LocalTime slot : doctor.slotsOn(date)) {
            if (!busy.contains(slot)) {
                return slot;
            }
        }
        return null;
    }
}
