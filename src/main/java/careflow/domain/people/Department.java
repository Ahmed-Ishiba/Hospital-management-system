/*
 * CareFlow - Smart Hospital Management System
 * OWNER: Member B - patients, doctors, departments and appointments
 *
 * Department.java - a hospital department that doctors belong to.
 * Only the display name and description can change; a department cannot be deleted
 * while any doctor still references it.
 */
package careflow.domain.people;

public class Department {

    private final String id;
    private String name;
    private String description;

    public Department(String id, String name, String description) {
        this.id = requireText(id, "id");
        this.name = requireText(name, "name");
        this.description = description == null ? "" : description.trim();
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public void rename(String newName) {
        this.name = requireText(newName, "name");
    }

    public void updateDescription(String newDescription) {
        this.description = newDescription == null ? "" : newDescription.trim();
    }

    /** Short human-readable summary used by combos and screens. */
    public String describe() {
        return description.isBlank() ? name : name + " - " + description;
    }

    /** Refuses deletion while at least one doctor still points at this department. */
    public void ensureDeletable(boolean referencedByDoctor) {
        if (referencedByDoctor) {
            throw new IllegalStateException(
                    "Department " + id + " cannot be deleted while doctors reference it.");
        }
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " cannot be null or empty");
        }
        return value.trim();
    }

    @Override
    public String toString() {
        return id + " " + name;
    }
}
