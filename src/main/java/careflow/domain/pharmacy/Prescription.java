/*
 * Prescription.java - what a doctor prescribed during an appointment, made of several lines.
 * It starts PENDING; dispense() hands out units (clamped to what the line still owes) and moves
 * the status to PARTIALLY_DISPENSED or DISPENSED. reject() closes it as REJECTED with a reason.
 * Once it is DISPENSED or REJECTED the prescription is closed and can no longer change.
 */
package careflow.domain.pharmacy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class Prescription {
    public enum Status {
        PENDING,
        PARTIALLY_DISPENSED,
        DISPENSED,
        REJECTED
    }

    private final String id;
    private final String appointmentId;
    private final String patientId;
    private final List<PrescriptionItem> items = new ArrayList<>();
    private Status status;
    private String rejectReason;

    public Prescription(String id, String appointmentId, String patientId) {
        this.id = requireText(id, "id");
        this.appointmentId = requireText(appointmentId, "appointmentId");
        this.patientId = requireText(patientId, "patientId");
        this.status = Status.PENDING;
        this.rejectReason = null;
    }

    /** Used when loading a prescription back from the file. */
    public Prescription(String id, String appointmentId, String patientId, Status status,
            String rejectReason, List<PrescriptionItem> items) {
        this.id = requireText(id, "id");
        this.appointmentId = requireText(appointmentId, "appointmentId");
        this.patientId = requireText(patientId, "patientId");
        this.status = Objects.requireNonNull(status, "status");
        this.rejectReason = status == Status.REJECTED
                ? requireText(rejectReason, "reject reason")
                : null;
        for (PrescriptionItem item : Objects.requireNonNull(items, "items")) {
            this.items.add(Objects.requireNonNull(item, "item"));
        }
    }

    public String getId() {
        return id;
    }

    public String getAppointmentId() {
        return appointmentId;
    }

    public String getPatientId() {
        return patientId;
    }

    public List<PrescriptionItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public Status getStatus() {
        return status;
    }

    public String getRejectReason() {
        return rejectReason;
    }

    public boolean isClosed() {
        return status == Status.DISPENSED || status == Status.REJECTED;
    }

    public void addItem(String medicationCode, int units) {
        requirePending("addItem");
        String code = requireCode(medicationCode, "medicationCode");
        int qty = requirePositive(units, "units");
        if (findItem(code) != null) {
            throw new IllegalArgumentException("Item with code " + code + " already exists in prescription.");
        }
        items.add(new PrescriptionItem(code, qty));
    }

    public int dispense(String medicationCode, int units) {
        if (isClosed()) {
            throw new IllegalStateException("Cannot dispense items from a closed prescription.");
        }
        PrescriptionItem item = requireItem(medicationCode);
        int applied = Math.min(requirePositive(units, "units"), item.remaining());
        if (applied == 0) {
            return 0;
        }
        item.dispense(applied);
        refreshStatus();
        return applied;
    }

    public void reject(String reason) {
        requirePending("reject");
        if (items.stream().anyMatch(item -> item.getDispensed() > 0)) {
            throw new IllegalStateException(
                    "prescription " + id + " has already been partly dispensed");
        }
        this.status = Status.REJECTED;
        this.rejectReason = requireText(reason, "reject reason");
    }

    /** Returns the line for that medicine, or null when the prescription does not have one. */
    public PrescriptionItem findItem(String medicationCode) {
        return items.stream()
                .filter(item -> item.getMedicationCode().equals(medicationCode))
                .findFirst()
                .orElse(null);
    }

    /** Units still owed across all lines. */
    public int remaining() {
        return items.stream().mapToInt(PrescriptionItem::remaining).sum();
    }

    public PrescriptionItem requireItem(String medicationCode) {
        String code = requireCode(medicationCode, "medicationCode");
        PrescriptionItem item = findItem(code);
        if (item == null) {
            throw new IllegalArgumentException("Item with code " + code + " not found in prescription.");
        }
        return item;
    }

    private void requirePending(String action) {
        if (status != Status.PENDING) {
            throw new IllegalStateException("Cannot " + action + " on a prescription that is not pending.");
        }
    }

    private void refreshStatus() {
        if (!items.isEmpty() && items.stream().allMatch(PrescriptionItem::isServed)) {
            status = Status.DISPENSED;
        } else if (items.stream().anyMatch(item -> item.getDispensed() > 0)) {
            status = Status.PARTIALLY_DISPENSED;
        } else {
            status = Status.PENDING;
        }
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }

    private static String requireCode(String code, String field) {
        return requireText(code, field);
    }

    private static int requirePositive(int value, String field) {
        if (value <= 0) {
            throw new IllegalArgumentException(field + " must be positive");
        }
        return value;
    }

    @Override
    public String toString() {
        return id + " " + status + " (" + items.size() + " lines)";
    }
}
