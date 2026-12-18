/*
 * CareFlow - Smart Hospital Management System
 * OWNER: Member B - patients, doctors, departments and appointments
 *
 * PatientActiveHandler.java - refuses a booking for an inactive patient.
 */
package careflow.service.validation;

import careflow.core.validation.OperationResult;
import careflow.core.validation.ResultCode;
import careflow.domain.people.Patient;

public class PatientActiveHandler extends ValidationHandler {

    private final Patient patient;

    public PatientActiveHandler(Patient patient) {
        this.patient = patient;
    }

    @Override
    protected OperationResult<Void> validate() {
        if (patient == null) {
            return failure(ResultCode.NOT_FOUND, "Patient not found.");
        }
        if (!patient.isActive()) {
            return failure(ResultCode.PATIENT_INACTIVE,
                    "Patient " + patient.getId() + " is inactive and cannot book appointments.");
        }
        return success();
    }
}
