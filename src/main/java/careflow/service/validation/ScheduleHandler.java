/*
 * CareFlow - Smart Hospital Management System
 * OWNER: Member B - patients, doctors, departments and appointments
 *
 * ScheduleHandler.java - refuses a time that is not one of the doctor's slots on that day.
 */
package careflow.service.validation;

import careflow.core.validation.OperationResult;
import careflow.core.validation.ResultCode;
import careflow.domain.people.Doctor;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public class ScheduleHandler extends ValidationHandler {

    private final Doctor doctor;
    private final LocalDate date;
    private final LocalTime start;

    public ScheduleHandler(Doctor doctor, LocalDate date, LocalTime start) {
        this.doctor = doctor;
        this.date = date;
        this.start = start;
    }

    @Override
    protected OperationResult<Void> validate() {
        if (doctor == null || date == null || start == null) {
            return failure(ResultCode.VALIDATION_ERROR, "Doctor, date and start time are required.");
        }
        List<LocalTime> slots = doctor.slotsOn(date);
        if (!slots.contains(start)) {
            return failure(ResultCode.OUTSIDE_SCHEDULE,
                    "Time " + start + " on " + date + " is outside " + doctor.getId() + "'s schedule.");
        }
        return success();
    }
}
