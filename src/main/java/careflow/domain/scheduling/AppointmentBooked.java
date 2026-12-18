/*
 * CareFlow - Smart Hospital Management System
 * OWNER: Member B - patients, doctors, departments and appointments
 *
 * AppointmentBooked.java - event published after a new appointment is stored.
 */
package careflow.domain.scheduling;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record AppointmentBooked(
        String appointmentId,
        String patientId,
        String doctorId,
        LocalDate date,
        LocalTime start,
        LocalDateTime at) {
}
