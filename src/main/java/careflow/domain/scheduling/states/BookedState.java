/*
 * CareFlow - Smart Hospital Management System
 * OWNER: Member B - patients, doctors, departments and appointments
 *
 * BookedState.java - appointment is booked and waiting for the patient.
 * Allows checkIn, cancel and reschedule; start/complete are refused.
 */
package careflow.domain.scheduling.states;

import careflow.core.validation.OperationResult;
import careflow.core.validation.ResultCode;
import careflow.domain.scheduling.Appointment;
import careflow.domain.scheduling.AppointmentState;
import careflow.domain.scheduling.TimeSlot;

public final class BookedState implements AppointmentState {

    @Override
    public OperationResult<Void> book(Appointment appointment) {
        return OperationResult.success(null, "Appointment is booked.");
    }

    @Override
    public OperationResult<Void> checkIn(Appointment appointment) {
        appointment.setState(new CheckedInState());
        return OperationResult.success(null, "Patient checked in.");
    }

    @Override
    public OperationResult<Void> start(Appointment appointment) {
        return AppointmentState.refused("start", name());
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
        if (newSlot == null) {
            return OperationResult.failure(ResultCode.VALIDATION_ERROR, "New slot is required.");
        }
        return OperationResult.success(null, "Appointment rescheduled.");
    }

    @Override
    public String name() {
        return "BOOKED";
    }
}
