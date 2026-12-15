/*
 * CareFlow - Smart Hospital Management System
 * OWNER: Member D - pharmacy, prescriptions and billing
 *
 * TODO(D): implement this file.
 * - fields: id, appointmentId, patientId, items, status, rejectReason
 * - addItem(...), dispense(code, qty) clamps to remaining, reject(reason)
 * - status PENDING/PARTIALLY_DISPENSED/DISPENSED/REJECTED; closed is final
 * Keep the rules in the owner's module; do not edit files owned by other members.
 */
package careflow.domain.pharmacy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import careflow.domain.pharmacy.PrescriptionItem;
import javautil.*;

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
        int qty = requireCount(units, "units");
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
        int applied = Math.min(requireCount(units, "units"), item.remaining());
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

    public PrescriptionItem findItem(String medicationCode) {
        return items.stream()
                .filter(item -> item.getMedicationCode().equals(medicationCode))
                .findFirst()
                .orElse(null);
    }

    public int remaining() {
        return items.stream().mapToInt(PrescriptionItem::remaining).sum();
    }

    public PrescriptionItem requireItem(String medicationCode) {
        String code = requireCode(medicationCode, "medicationCode");
        return findItem(code).orElseThrow(
                () -> new IllegalArgumentException("Item with code " + code + " not found in prescription."));
    }

    private void requirePending(String action) {
        if (status != Status.PENDING) {
            throw new IllegalStateException("Cannot " + action + " on a prescription that is not pending.");
        }
    }

    private void refreshStatus() {
        if (items.stream().allMatch(PrescriptionItem::isServed)) {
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

    private static int requireCount(int value, String field) {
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
