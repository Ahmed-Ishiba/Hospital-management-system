/*
 * PrescriptionItem.java - one line of a prescription: a medicine and how many units were asked for.
 * requested never changes; dispensed grows as the pharmacy hands units out. remaining() is what is
 * still owed, and isServed() says when the line is complete.
 */
package careflow.domain.pharmacy;

public final class PrescriptionItem {
    private final String medicationCode;
    private final int requested;
    private int dispensed;

    public PrescriptionItem(String medicationCode, int requested) {
        this(medicationCode, requested, 0);
    }

    /** Used when loading a partly dispensed line back from the file. */
    public PrescriptionItem(String medicationCode, int requested, int dispensed) {
        this.medicationCode = requireCode(medicationCode, "medicationCode");
        this.requested = requirePositive(requested, "requested");
        this.dispensed = requireDispensed(dispensed, requested);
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

    public boolean isServed() {
        return dispensed >= requested;
    }

    public void dispense(int units) {
        int newDispensed = this.dispensed + requirePositive(units, "units");
        if (newDispensed > requested) {
            throw new IllegalArgumentException("Cannot dispense more than requested.");
        }
        this.dispensed = newDispensed;
    }

    private static String requireCode(String code, String fieldName) {
        if (code == null || code.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " cannot be null or empty.");
        }
        return code.trim();
    }

    private static int requirePositive(int count, String fieldName) {
        if (count <= 0) {
            throw new IllegalArgumentException(fieldName + " cannot be negative or zero.");
        }
        return count;
    }

    private static int requireDispensed(int dispensed, int requested) {
        if (dispensed < 0 || dispensed > requested) {
            throw new IllegalArgumentException("Dispensed must be between 0 and requested.");
        }
        return dispensed;
    }
}
