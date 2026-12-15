/*
 * CareFlow - Smart Hospital Management System
 * OWNER: Member D - pharmacy, prescriptions and billing
 *
 * TODO(D): implement this file.
 * - fields: medicationCode, requested, dispensed
 * - remaining() = requested - dispensed; isServed()
 * Keep the rules in the owner's module; do not edit files owned by other members.
 */
package careflow.domain.pharmacy;

public final class PrescriptionItem {
    private final String medicationCode;
    private final int requested;
    private int dispensed;

    public PrescriptionItem(String medicationCode, int requested) {
        this.medicationCode = requireCode(medicationCode, "medicationCode");
        this.requested = requireCount(requested, "requested");
        this.dispensed = requireSispensed(dispensed, requested);
    }

    public String getMedicationCode() {
        return medicationCode;
    }

    public int getRequested() {
        return requested;
    }

    public int getDispensed() {
        return dispensed;
    }

    public int remaining() {
        return requested - dispensed;
    }

    boolean isServed() {
        return dispensed >= requested;
    }

    public void dispense(int units) {
        int newDispensed = this.dispensed + requireCount(units, "units");
        if (newDispensed > requested) {
            throw new IllegalArgumentException("Cannot dispense more than requested.");
        }
        this.dispensed = newDispensed;
    }

    private static String requireCode(String code, String fieldName) {
        if (code == null || code.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " cannot be null or empty.");
        }
        return code;
    }

    private static int requireCount(int count, String fieldName) {
        if (count <= 0) {
            throw new IllegalArgumentException(fieldName + " cannot be negative or zero.");
        }
        return count;
    }

    private static int requireSispensed(int dispensed, int requested) {
        if (dispensed < 0 || dispensed > requested) {
            throw new IllegalArgumentException("Dispensed must be between 0 and requested.");
        }
        return dispensed;
    }
}
