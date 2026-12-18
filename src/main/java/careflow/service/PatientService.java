/*
 * CareFlow - Smart Hospital Management System
 * OWNER: Member B - patients, doctors, departments and appointments
 *
 * PatientService.java - registers and maintains patient records in the repository.
 * A duplicate identity (same name, birth date and phone) is refused with DUPLICATE_PATIENT;
 * successful registration publishes PatientRegistered. Deactivation keeps the record for
 * old visits and blocks new bookings without deleting history.
 */
package careflow.service;

import careflow.core.validation.OperationResult;
import careflow.core.validation.ResultCode;
import careflow.domain.people.Patient;
import careflow.domain.people.PatientRegistered;
import careflow.persistence.Repository;
import careflow.platform.Clock;
import careflow.platform.EventBus;
import careflow.platform.IdGenerator;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public class PatientService {

    private final Repository<Patient, String> patients;
    private final IdGenerator ids;
    private final EventBus events;
    private final Clock clock;

    public PatientService(Repository<Patient, String> patients, IdGenerator ids,
            EventBus events, Clock clock) {
        this.patients = Objects.requireNonNull(patients, "patients");
        this.ids = Objects.requireNonNull(ids, "ids");
        this.events = Objects.requireNonNull(events, "events");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public synchronized OperationResult<Patient> register(String name, String phone,
            LocalDate birthDate, String address, String emergencyContact) {
        if (name == null || name.isBlank()) {
            return OperationResult.failure(ResultCode.VALIDATION_ERROR, "Patient name is required.");
        }
        if (phone == null || phone.isBlank()) {
            return OperationResult.failure(ResultCode.VALIDATION_ERROR, "Phone number is required.");
        }
        if (birthDate == null) {
            return OperationResult.failure(ResultCode.VALIDATION_ERROR, "Birth date is required.");
        }
        if (birthDate.isAfter(clock.today())) {
            return OperationResult.failure(ResultCode.VALIDATION_ERROR,
                    "Birth date cannot be in the future.");
        }

        String candidateKey = duplicateKey(name, phone, birthDate);
        for (Patient existing : patients.findAll()) {
            if (existing.duplicateKey().equals(candidateKey)) {
                return OperationResult.failure(ResultCode.DUPLICATE_PATIENT,
                        "A patient with the same name, birth date and phone already exists ("
                                + existing.getId() + ").");
            }
        }

        String id = ids.next("P");
        Patient patient;
        try {
            patient = new Patient(id, name, phone, birthDate, address, emergencyContact);
        } catch (IllegalArgumentException invalid) {
            return OperationResult.failure(ResultCode.VALIDATION_ERROR, invalid.getMessage());
        }
        patients.save(patient);
        events.publish(new PatientRegistered(patient.getId(), patient.getName(), clock.now()));
        return OperationResult.success(patient, "Patient " + id + " registered.");
    }

    public synchronized OperationResult<Patient> update(String patientId, String name,
            String phone, String address, String emergencyContact) {
        Patient patient = patientId == null ? null : patients.findById(patientId).orElse(null);
        if (patient == null) {
            return OperationResult.failure(ResultCode.NOT_FOUND, "Patient " + patientId + " not found.");
        }
        if (name == null || name.isBlank()) {
            return OperationResult.failure(ResultCode.VALIDATION_ERROR, "Patient name is required.");
        }
        if (phone == null || phone.isBlank()) {
            return OperationResult.failure(ResultCode.VALIDATION_ERROR, "Phone number is required.");
        }

        String candidateKey = duplicateKey(name, phone, patient.getBirthDate());
        for (Patient existing : patients.findAll()) {
            if (!existing.getId().equals(patient.getId())
                    && existing.duplicateKey().equals(candidateKey)) {
                return OperationResult.failure(ResultCode.DUPLICATE_PATIENT,
                        "Another patient already has the same name, birth date and phone ("
                                + existing.getId() + ").");
            }
        }

        patient.rename(name);
        patient.updateContact(phone, address, emergencyContact);
        patients.save(patient);
        return OperationResult.success(patient, "Patient " + patient.getId() + " updated.");
    }

    public synchronized OperationResult<Patient> deactivate(String patientId) {
        Patient patient = patientId == null ? null : patients.findById(patientId).orElse(null);
        if (patient == null) {
            return OperationResult.failure(ResultCode.NOT_FOUND, "Patient " + patientId + " not found.");
        }
        patient.deactivate();
        patients.save(patient);
        return OperationResult.success(patient, "Patient " + patient.getId() + " deactivated.");
    }

    public synchronized OperationResult<Patient> activate(String patientId) {
        Patient patient = patientId == null ? null : patients.findById(patientId).orElse(null);
        if (patient == null) {
            return OperationResult.failure(ResultCode.NOT_FOUND, "Patient " + patientId + " not found.");
        }
        patient.activate();
        patients.save(patient);
        return OperationResult.success(patient, "Patient " + patient.getId() + " activated.");
    }

    public Optional<Patient> find(String patientId) {
        if (patientId == null || patientId.isBlank()) {
            return Optional.empty();
        }
        return patients.findById(patientId.trim());
    }

    /** Free-text search over id, name and phone; blank returns every patient. */
    public List<Patient> search(String query) {
        String needle = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        List<Patient> result = new ArrayList<>();
        for (Patient patient : patients.findAll()) {
            if (needle.isEmpty()
                    || patient.getId().toLowerCase(Locale.ROOT).contains(needle)
                    || patient.getName().toLowerCase(Locale.ROOT).contains(needle)
                    || patient.getPhone().toLowerCase(Locale.ROOT).contains(needle)) {
                result.add(patient);
            }
        }
        result.sort(Comparator.comparing(Patient::getId));
        return result;
    }

    public List<Patient> all() {
        return search("");
    }

    private static String duplicateKey(String name, String phone, LocalDate birthDate) {
        return name.trim().toLowerCase(Locale.ROOT) + "|" + birthDate + "|"
                + phone.trim().toLowerCase(Locale.ROOT);
    }
}
