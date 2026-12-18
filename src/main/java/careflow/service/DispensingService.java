/*
 * DispensingService.java - the pharmacy's "fill a prescription" action.
 * dispense() checks every requested line against the shelf first (so it is all or nothing),
 * then decreases stock and saves both sides, and finally publishes PrescriptionDispensed
 * (plus StockLow for any shelf that fell to its reorder level). reject() refuses a
 * prescription with a reason, and open() lists the prescriptions still waiting to be filled.
 */
package careflow.service;

import careflow.domain.pharmacy.*;
import careflow.persistence.Repository;
import careflow.platform.*;

import java.time.LocalDateTime;
import java.util.*;

public final class DispensingService {

    private final Repository<Prescription> prescriptions;
    private final Repository<StockItem> stock;
    private final EventBus events;
    private final Clock clock;

    public DispensingService(Repository<Prescription> prescriptions,
            Repository<StockItem> stock,
            EventBus events,
            Clock clock) {
        this.prescriptions = Objects.requireNonNull(prescriptions, "prescriptions");
        this.stock = Objects.requireNonNull(stock, "stock");
        this.events = Objects.requireNonNull(events, "events");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public OperationResult<Prescription> dispense(String prescriptionId, Map<String, Integer> quantities) {
        if (prescriptionId == null || prescriptionId.isBlank()) {
            return OperationResult.fail(ResultCode.VALIDATION_FAILED, "prescription id is required");
        }
        if (quantities == null || quantities.isEmpty()) {
            return OperationResult.fail(ResultCode.VALIDATION_FAILED, "no quantities were entered");
        }
        Prescription prescription = prescriptions.findById(prescriptionId);
        if (prescription == null) {
            return OperationResult.fail(ResultCode.NOT_FOUND, "no prescription " + prescriptionId);
        }
        if (prescription.isClosed()) {
            return OperationResult.fail(ResultCode.INVALID_TRANSITION,
                    "prescription " + prescriptionId + " is already " + prescription.getStatus());
        }

        // First pass: check every line, change nothing yet.
        Map<String, Integer> applied = new LinkedHashMap<>();
        Map<String, StockItem> shelves = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> entry : quantities.entrySet()) {
            String medicationCode = entry.getKey();
            Integer units = entry.getValue();
            if (medicationCode == null || medicationCode.isBlank()) {
                return OperationResult.fail(ResultCode.VALIDATION_FAILED, "a medication code is missing");
            }
            if (units == null || units <= 0) {
                return OperationResult.fail(ResultCode.INVALID_AMOUNT,
                        "quantity for " + medicationCode + " must be positive");
            }
            PrescriptionItem line = prescription.findItem(medicationCode);
            if (line == null) {
                return OperationResult.fail(ResultCode.VALIDATION_FAILED,
                        "prescription " + prescriptionId + " has no line for " + medicationCode);
            }
            if (line.remaining() == 0) {
                return OperationResult.fail(ResultCode.INVALID_TRANSITION,
                        medicationCode + " is already fully dispensed");
            }
            StockItem shelf = stock.findById(medicationCode);
            if (shelf == null) {
                return OperationResult.fail(ResultCode.NOT_FOUND, "no stock row for " + medicationCode);
            }
            int needed = Math.min(units, line.remaining());
            if (shelf.available() < needed) {
                return OperationResult.fail(ResultCode.STOCK_SHORT,
                        medicationCode + ": needs " + needed + ", only " + shelf.available() + " in stock");
            }
            applied.put(medicationCode, needed);
            shelves.put(medicationCode, shelf);
        }

        // Second pass: everything was validated, so this cannot fail.
        for (Map.Entry<String, Integer> entry : applied.entrySet()) {
            prescription.dispense(entry.getKey(), entry.getValue());
            shelves.get(entry.getKey()).take(entry.getValue());
        }

        for (StockItem shelf : shelves.values()) {
            stock.save(shelf);
        }
        prescriptions.save(prescription);

        LocalDateTime at = clock.now();
        events.publish(new PrescriptionDispensed(
                prescription.getId(), prescription.getPatientId(), applied, at));
        for (StockItem shelf : shelves.values()) {
            if (shelf.isLow()) {
                events.publish(new StockLow(shelf.getMedicationCode(), shelf.available(), shelf.getReorderLevel()));
            }
        }
        return OperationResult.ok(prescription);
    }

    public OperationResult<Prescription> reject(String prescriptionId, String reason) {
        if (prescriptionId == null || prescriptionId.isBlank()) {
            return OperationResult.fail(ResultCode.VALIDATION_FAILED, "prescription id is required");
        }
        if (reason == null || reason.isBlank()) {
            return OperationResult.fail(ResultCode.VALIDATION_FAILED, "a reason is required");
        }
        Prescription prescription = prescriptions.findById(prescriptionId);
        if (prescription == null) {
            return OperationResult.fail(ResultCode.NOT_FOUND, "no prescription " + prescriptionId);
        }
        if (prescription.isClosed()) {
            return OperationResult.fail(ResultCode.INVALID_TRANSITION,
                    "prescription " + prescriptionId + " is already " + prescription.getStatus());
        }
        try {
            prescription.reject(reason);
        } catch (IllegalStateException | IllegalArgumentException refusal) {
            return OperationResult.fail(ResultCode.INVALID_TRANSITION, refusal.getMessage());
        }
        prescriptions.save(prescription);
        return OperationResult.ok(prescription);
    }

    public List<Prescription> open() {
        List<Prescription> result = new ArrayList<>();
        for (Prescription prescription : prescriptions.findAll()) {
            if (!prescription.isClosed()) {
                result.add(prescription);
            }
        }
        return result;
    }
}
