/*
 * CareFlow - Smart Hospital Management System
 * OWNER: Member B - patients, doctors, departments and appointments
 *
 * AppointmentState.java - contract implemented by each appointment lifecycle state.
 * Every event returns an OperationResult so an illegal transition is reported with
 * INVALID_TRANSITION instead of throwing. The state objects update the appointment
 * through Appointment.setState(...) when a transition is allowed.
 */
package careflow.domain.scheduling;

import careflow.core.validation.OperationResult;
import careflow.core.validation.ResultCode;
import careflow.domain.scheduling.states.BookedState;
import careflow.domain.scheduling.states.CancelledState;
import careflow.domain.scheduling.states.CheckedInState;
import careflow.domain.scheduling.states.CompletedState;
import careflow.domain.scheduling.states.InConsultationState;
import careflow.domain.scheduling.states.NoShowState;

public interface AppointmentState {

    OperationResult<Void> book(Appointment appointment);

    OperationResult<Void> checkIn(Appointment appointment);

    OperationResult<Void> start(Appointment appointment);

    OperationResult<Void> complete(Appointment appointment);

    OperationResult<Void> cancel(Appointment appointment);

    OperationResult<Void> reschedule(Appointment appointment, TimeSlot newSlot);

    /** Status name stored in appointments.csv and shown in tables. */
    String name();

    default boolean isTerminal() {
        return false;
    }

    static OperationResult<Void> refused(String event, String stateName) {
        return OperationResult.failure(ResultCode.INVALID_TRANSITION,
                "Cannot " + event + " an appointment in " + stateName + " state.");
    }

    /** Rehydrates a state from the status column of appointments.csv. */
    static AppointmentState parse(String stateName) {
        if (stateName == null || stateName.isBlank()) {
            throw new IllegalArgumentException("Appointment state cannot be blank");
        }
        return switch (stateName.trim().toUpperCase(java.util.Locale.ROOT)) {
            case "BOOKED" -> new BookedState();
            case "CHECKED_IN" -> new CheckedInState();
            case "IN_CONSULTATION" -> new InConsultationState();
            case "COMPLETED" -> new CompletedState();
            case "CANCELLED" -> new CancelledState();
            case "NO_SHOW" -> new NoShowState();
            default -> throw new IllegalArgumentException("Unknown appointment state: " + stateName);
        };
    }
}
