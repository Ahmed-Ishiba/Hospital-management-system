/*
 * CareFlow - Smart Hospital Management System
 * OWNER: Member B - patients, doctors, departments and appointments
 *
 * SlotFreeHandler.java - refuses a slot already held by another appointment.
 * Cancelled and no-show appointments release their slot; an appointment being
 * rescheduled can exclude itself by id.
 */
package careflow.service.validation;

import careflow.core.validation.OperationResult;
import careflow.core.validation.ResultCode;
import careflow.domain.scheduling.Appointment;
import careflow.domain.scheduling.TimeSlot;
import careflow.persistence.Repository;

public class SlotFreeHandler extends ValidationHandler {

    private final Repository<Appointment, String> appointments;
    private final TimeSlot slot;
    private final String excludeAppointmentId;

    public SlotFreeHandler(Repository<Appointment, String> appointments, TimeSlot slot) {
        this(appointments, slot, null);
    }

    public SlotFreeHandler(Repository<Appointment, String> appointments, TimeSlot slot,
            String excludeAppointmentId) {
        this.appointments = appointments;
        this.slot = slot;
        this.excludeAppointmentId = excludeAppointmentId;
    }

    @Override
    protected OperationResult<Void> validate() {
        if (appointments == null || slot == null) {
            return failure(ResultCode.VALIDATION_ERROR, "Appointment repository and slot are required.");
        }
        for (Appointment existing : appointments.findAll()) {
            if (existing == null || !existing.holdsSlot()) {
                continue;
            }
            if (excludeAppointmentId != null && excludeAppointmentId.equals(existing.getId())) {
                continue;
            }
            if (existing.getSlot().overlaps(slot)) {
                return failure(ResultCode.SLOT_TAKEN,
                        "Slot " + slot.getStart() + " on " + slot.getDate()
                                + " for " + slot.getDoctorId() + " is already taken.");
            }
        }
        return success();
    }
}
