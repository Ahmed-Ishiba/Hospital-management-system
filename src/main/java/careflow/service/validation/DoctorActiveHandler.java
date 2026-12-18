/*
 * CareFlow - Smart Hospital Management System
 * OWNER: Member B - patients, doctors, departments and appointments
 *
 * DoctorActiveHandler.java - refuses a booking for an inactive doctor.
 */
package careflow.service.validation;

import careflow.core.validation.OperationResult;
import careflow.core.validation.ResultCode;
import careflow.domain.people.Doctor;

public class DoctorActiveHandler extends ValidationHandler {

    private final Doctor doctor;

    public DoctorActiveHandler(Doctor doctor) {
        this.doctor = doctor;
    }

    @Override
    protected OperationResult<Void> validate() {
        if (doctor == null) {
            return failure(ResultCode.NOT_FOUND, "Doctor not found.");
        }
        if (!doctor.isActive()) {
            return failure(ResultCode.DOCTOR_INACTIVE,
                    "Doctor " + doctor.getId() + " is inactive and is not accepting bookings.");
        }
        return success();
    }
}
