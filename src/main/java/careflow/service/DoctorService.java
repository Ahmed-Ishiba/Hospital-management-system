/*
 * CareFlow - Smart Hospital Management System
 * OWNER: Member B - patients, doctors, departments and appointments
 *
 * DoctorService.java - keeps the doctor roster and the department list.
 * The screens never touch repositories: they call this service, which validates the input,
 * returns an OperationResult (never throws for expected problems) and saves through the
 * repositories. Adding a department is just a new row, so no existing code changes.
 */
package careflow.service;

import careflow.core.validation.OperationResult;
import careflow.core.validation.ResultCode;
import careflow.domain.people.Department;
import careflow.domain.people.Doctor;
import careflow.domain.people.WorkingSchedule;
import careflow.persistence.Repository;
import careflow.platform.IdGenerator;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class DoctorService {

    private final Repository<Doctor, String> doctors;
    private final Repository<Department, String> departments;
    private final IdGenerator ids;

    public DoctorService(Repository<Doctor, String> doctors,
            Repository<Department, String> departments,
            IdGenerator ids) {
        this.doctors = Objects.requireNonNull(doctors, "doctors");
        this.departments = Objects.requireNonNull(departments, "departments");
        this.ids = Objects.requireNonNull(ids, "ids");
    }

    public synchronized OperationResult<Doctor> addDoctor(String name, String departmentId,
            String specialty, BigDecimal fee, WorkingSchedule schedule) {
        if (departmentId == null || departments.findById(departmentId).isEmpty()) {
            return OperationResult.failure(ResultCode.NOT_FOUND, "Department " + departmentId + " not found.");
        }
        Doctor doctor;
        try {
            doctor = new Doctor(ids.next("D"), name, departmentId, specialty, fee, schedule);
        } catch (IllegalArgumentException | NullPointerException invalid) {
            return OperationResult.failure(ResultCode.VALIDATION_ERROR, invalid.getMessage());
        }
        doctors.save(doctor);
        return OperationResult.success(doctor, "Doctor " + doctor.getId() + " added.");
    }

    public synchronized OperationResult<Doctor> updateDoctor(String doctorId, String name,
            String departmentId, String specialty, BigDecimal fee, WorkingSchedule schedule) {
        Doctor doctor = doctorId == null ? null : doctors.findById(doctorId).orElse(null);
        if (doctor == null) {
            return OperationResult.failure(ResultCode.NOT_FOUND, "Doctor " + doctorId + " not found.");
        }
        if (departmentId == null || departments.findById(departmentId).isEmpty()) {
            return OperationResult.failure(ResultCode.NOT_FOUND, "Department " + departmentId + " not found.");
        }
        try {
            doctor.update(name, departmentId, specialty, fee, schedule);
        } catch (IllegalArgumentException | NullPointerException invalid) {
            return OperationResult.failure(ResultCode.VALIDATION_ERROR, invalid.getMessage());
        }
        doctors.save(doctor);
        return OperationResult.success(doctor, "Doctor " + doctor.getId() + " updated.");
    }

    /** Future appointments are kept; the doctor just stops accepting new bookings. */
    public synchronized OperationResult<Doctor> deactivate(String doctorId) {
        Doctor doctor = doctorId == null ? null : doctors.findById(doctorId).orElse(null);
        if (doctor == null) {
            return OperationResult.failure(ResultCode.NOT_FOUND, "Doctor " + doctorId + " not found.");
        }
        doctor.deactivate();
        doctors.save(doctor);
        return OperationResult.success(doctor, "Doctor " + doctor.getId() + " deactivated.");
    }

    public synchronized OperationResult<Doctor> activate(String doctorId) {
        Doctor doctor = doctorId == null ? null : doctors.findById(doctorId).orElse(null);
        if (doctor == null) {
            return OperationResult.failure(ResultCode.NOT_FOUND, "Doctor " + doctorId + " not found.");
        }
        doctor.activate();
        doctors.save(doctor);
        return OperationResult.success(doctor, "Doctor " + doctor.getId() + " activated.");
    }

    public synchronized OperationResult<Department> addDepartment(String name, String description) {
        if (name == null || name.isBlank()) {
            return OperationResult.failure(ResultCode.VALIDATION_ERROR, "Department name is required.");
        }
        for (Department existing : departments.findAll()) {
            if (existing.getName().equalsIgnoreCase(name.trim())) {
                return OperationResult.failure(ResultCode.ALREADY_EXISTS,
                        "Department " + existing.getName() + " already exists.");
            }
        }
        Department department = new Department(nextDepartmentId(), name, description);
        departments.save(department);
        return OperationResult.success(department, "Department " + department.getName() + " added.");
    }

    public Optional<Doctor> find(String doctorId) {
        if (doctorId == null || doctorId.isBlank()) {
            return Optional.empty();
        }
        return doctors.findById(doctorId.trim());
    }

    public List<Doctor> all() {
        List<Doctor> result = new ArrayList<>(doctors.findAll());
        result.sort(Comparator.comparing(Doctor::getId));
        return result;
    }

    public List<Doctor> active() {
        List<Doctor> result = new ArrayList<>();
        for (Doctor doctor : all()) {
            if (doctor.isActive()) {
                result.add(doctor);
            }
        }
        return result;
    }

    /** Doctors of one department; a null or blank id returns everyone. */
    public List<Doctor> byDepartment(String departmentId) {
        if (departmentId == null || departmentId.isBlank()) {
            return all();
        }
        List<Doctor> result = new ArrayList<>();
        for (Doctor doctor : all()) {
            if (doctor.getDepartmentId().equals(departmentId)) {
                result.add(doctor);
            }
        }
        return result;
    }

    public List<Department> departments() {
        List<Department> result = new ArrayList<>(departments.findAll());
        result.sort(Comparator.comparing(Department::getId));
        return result;
    }

    public String departmentName(String departmentId) {
        return departments.findById(departmentId).map(Department::getName).orElse(departmentId);
    }

    /** Department ids look like DEP-01; the next one is the highest number plus one. */
    private String nextDepartmentId() {
        int highest = 0;
        for (Department department : departments.findAll()) {
            String id = department.getId();
            if (id.startsWith("DEP-")) {
                try {
                    highest = Math.max(highest, Integer.parseInt(id.substring(4)));
                } catch (NumberFormatException ignored) {
                    // an id that does not follow the pattern is simply skipped
                }
            }
        }
        return String.format("DEP-%02d", highest + 1);
    }
}
