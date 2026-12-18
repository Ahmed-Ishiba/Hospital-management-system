/*
 * CareFlow - Smart Hospital Management System
 * OWNER: Member B - patients, doctors, departments and appointments
 *
 * AppointmentCancelled.java - event published after an appointment is cancelled.
 */
package careflow.domain.scheduling;

import java.time.LocalDateTime;

public record AppointmentCancelled(String appointmentId, LocalDateTime at) {
}
