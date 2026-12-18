/*
 * CareFlow - Smart Hospital Management System
 * OWNER: Member B - patients, doctors, departments and appointments
 *
 * InConsultationState.java - the doctor is seeing the patient.
 * Only complete is allowed; cancelling once the consultation started is refused.
 */
package careflow.domain.scheduling.states;

import careflow.core.validation.OperationResult;
import careflow.domain.scheduling.Appointment;
import careflow.domain.scheduling.AppointmentState;
import careflow.domain.scheduling.TimeSlot;

public final class InConsultationState implements AppointmentState {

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
        return AppointmentState.refused("start", name());
    }

    @Override
    public OperationResult<Void> complete(Appointment appointment) {
        appointment.setState(new CompletedState());
        return OperationResult.success(null, "Appointment completed.");
    }

    @Override
    public OperationResult<Void> cancel(Appointment appointment) {
        return AppointmentState.refused("cancel", name());
    }

    @Override
    public OperationResult<Void> reschedule(Appointment appointment, TimeSlot newSlot) {
        return AppointmentState.refused("reschedule", name());
    }

    @Override
    public String name() {
        return "IN_CONSULTATION";
    }
}
