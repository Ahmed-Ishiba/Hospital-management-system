/*
 * CareFlow - Smart Hospital Management System
 * OWNER: Member B - patients, doctors, departments and appointments
 *
 * Patient.java - one patient in the registry.
 * Keeps the id stable while contact details can be updated; the duplicate identity
 * key is name + birth date + phone. A patient is never deleted, only deactivated,
 * so old appointments and invoices keep pointing at the record.
 */
package careflow.domain.people;

import careflow.platform.SystemClock;

import java.time.LocalDate;
import java.util.Locale;

public class Patient {

    private final String id;
    private String name;
    private String phone;
    private final LocalDate birthDate;
    private String address;
    private String emergencyContact;
    private boolean active;

    public Patient(String id, String name, String phone, LocalDate birthDate,
            String address, String emergencyContact) {
        this.id = requireText(id, "id");
        this.name = requireText(name, "name");
        this.phone = requireText(phone, "phone");
        this.birthDate = requireBirthDate(birthDate);
        this.address = address == null ? "" : address.trim();
        this.emergencyContact = emergencyContact == null ? "" : emergencyContact.trim();
        this.active = true;
    }

    /** Used when rehydrating a record from CSV. */
    public Patient(String id, String name, String phone, LocalDate birthDate,
            String address, String emergencyContact, boolean active) {
        this(id, name, phone, birthDate, address, emergencyContact);
        this.active = active;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getPhone() {
        return phone;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public String getAddress() {
        return address;
    }

    public String getEmergencyContact() {
        return emergencyContact;
    }

    public boolean isActive() {
        return active;
    }

    public void rename(String newName) {
        this.name = requireText(newName, "name");
    }

    public void updateContact(String newPhone, String newAddress, String newEmergencyContact) {
        this.phone = requireText(newPhone, "phone");
        this.address = newAddress == null ? "" : newAddress.trim();
        this.emergencyContact = newEmergencyContact == null ? "" : newEmergencyContact.trim();
    }

    public void deactivate() {
        this.active = false;
    }

    public void activate() {
        this.active = true;
    }

    /** Duplicate identity used by PatientService before inserting a record. */
    public String duplicateKey() {
        return normalize(name) + "|" + birthDate + "|" + normalize(phone);
    }

    private static String normalize(String value) {
        return value.trim().toLowerCase(Locale.ROOT);
    }

    private static LocalDate requireBirthDate(LocalDate value) {
        if (value == null) {
            throw new IllegalArgumentException("birthDate cannot be null");
        }
        if (value.isAfter(new SystemClock().today())) {
            throw new IllegalArgumentException("birthDate cannot be in the future");
        }
        return value;
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " cannot be null or empty");
        }
        return value.trim();
    }

    @Override
    public String toString() {
        return id + " " + name + (active ? "" : " (inactive)");
    }
}
