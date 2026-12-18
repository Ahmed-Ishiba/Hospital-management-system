/*
 * CareFlow - Smart Hospital Management System
 * OWNER: Member B - patients, doctors, departments and appointments
 *
 * CheckedInState.java - patient arrived and is in the queue.
 * Allows start and cancel; a second check-in is refused as INVALID_TRANSITION.
 */
package careflow.domain.scheduling.states;

import careflow.core.validation.OperationResult;
import careflow.domain.scheduling.Appointment;
import careflow.domain.scheduling.AppointmentState;
import careflow.domain.scheduling.TimeSlot;

public final class CheckedInState implements AppointmentState {

    @Override
    public OperationResult<Void> book(Appointment appointment) {
        return AppointmentState.refused("book", name());
    }

    @Override
    public OperationResult<Void> checkIn(Appointment appointment) {
        return AppointmentState.refused("check in", name());
    }

    @Override
    public OperationResult<Void> start(Appointment appointment) {
        appointment.setState(new InConsultationState());
        return OperationResult.success(null, "Consultation started.");
    }

    @Override
    public OperationResult<Void> complete(Appointment appointment) {
        return AppointmentState.refused("complete", name());
    }

    @Override
    public OperationResult<Void> cancel(Appointment appointment) {
        appointment.setState(new CancelledState());
        return OperationResult.success(null, "Appointment cancelled.");
    }

    @Override
    public OperationResult<Void> reschedule(Appointment appointment, TimeSlot newSlot) {
        return AppointmentState.refused("reschedule", name());
    }

    @Override
    public String name() {
        return "CHECKED_IN";
    }
}
