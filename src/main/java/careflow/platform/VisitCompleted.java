/*
 * VisitCompleted.java - event published once a consultation closes its appointment.
 * QueuePanel and the dashboard listen for it so the waiting list and activity feed stay current.
 */
package careflow.platform;

import java.time.LocalDateTime;

public record VisitCompleted(
        String appointmentId,
        String patientId,
        String doctorId,
        String consultationId,
        LocalDateTime at) {
}
