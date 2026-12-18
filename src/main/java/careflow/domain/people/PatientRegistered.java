/*
 * CareFlow - Smart Hospital Management System
 * OWNER: Member B - patients, doctors, departments and appointments
 *
 * PatientRegistered.java - event published after a new patient joins the registry.
 */
package careflow.domain.people;

import java.time.LocalDateTime;

public record PatientRegistered(String patientId, String name, LocalDateTime at) {
}
