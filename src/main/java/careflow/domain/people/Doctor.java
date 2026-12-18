/*
 * CareFlow - Smart Hospital Management System
 * OWNER: Member B - patients, doctors, departments and appointments
 *
 * Doctor.java - a doctor on the hospital roster.
 * Carries the department, specialty, consultation fee and weekly working schedule.
 * Deactivating a doctor only blocks new bookings; existing future appointments stay.
 */
package careflow.domain.people;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;

public class Doctor {

    private final String id;
    private String name;
    private String departmentId;
    private String specialty;
    private BigDecimal fee;
    private WorkingSchedule schedule;
    private boolean active;

    public Doctor(String id, String name, String departmentId, String specialty,
            BigDecimal fee, WorkingSchedule schedule) {
        this(id, name, departmentId, specialty, fee, schedule, true);
    }

    /** Used when rehydrating from CSV or preserving status while editing. */
    public Doctor(String id, String name, String departmentId, String specialty,
            BigDecimal fee, WorkingSchedule schedule, boolean active) {
        this.id = requireText(id, "id");
        this.name = requireText(name, "name");
        this.departmentId = requireText(departmentId, "departmentId");
        this.specialty = requireText(specialty, "specialty");
        this.fee = requireFee(fee);
        this.schedule = Objects.requireNonNull(schedule, "schedule cannot be null");
        this.schedule.validate();
        this.active = active;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDepartmentId() {
        return departmentId;
    }

    public String getSpecialty() {
        return specialty;
    }

    public BigDecimal getFee() {
        return fee;
    }

    public WorkingSchedule getSchedule() {
        return schedule;
    }

    public boolean isActive() {
        return active;
    }

    public List<LocalTime> slotsOn(LocalDate date) {
        return schedule.slotsOn(date);
    }

    public boolean isAvailableOn(LocalDate date) {
        return active && schedule.isWorkingDay(date) && !schedule.slotsOn(date).isEmpty();
    }

    public void deactivate() {
        this.active = false;
    }

    public void activate() {
        this.active = true;
    }

    public void update(String newName, String newDepartmentId, String newSpecialty,
            BigDecimal newFee, WorkingSchedule newSchedule) {
        this.name = requireText(newName, "name");
        this.departmentId = requireText(newDepartmentId, "departmentId");
        this.specialty = requireText(newSpecialty, "specialty");
        this.fee = requireFee(newFee);
        Objects.requireNonNull(newSchedule, "schedule cannot be null");
        newSchedule.validate();
        this.schedule = newSchedule;
    }

    private static BigDecimal requireFee(BigDecimal value) {
        if (value == null || value.signum() < 0) {
            throw new IllegalArgumentException("fee cannot be null or negative");
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " cannot be null or empty");
        }
        return value.trim();
    }

    @Override
    public String toString() {
        return id + " " + name + " (" + specialty + ")";
    }
}
