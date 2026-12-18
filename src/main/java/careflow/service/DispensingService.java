/*
 * DispensingService.java - the pharmacy's "fill a prescription" action.
 * dispense() checks every requested line against the shelf first (so it is all or nothing),
 * then decreases stock and saves both sides, and finally publishes PrescriptionDispensed
 * (plus StockLow for any shelf that fell to its reorder level). reject() refuses a
 * prescription with a reason, and open() lists the prescriptions still waiting to be filled.
 */
package careflow.service;

import careflow.core.validation.OperationResult;
import careflow.core.validation.ResultCode;
import careflow.domain.pharmacy.*;
import careflow.persistence.Repository;
import careflow.platform.Clock;
import careflow.platform.EventBus;

import java.time.LocalDateTime;
import java.util.*;

public final class DispensingService {

    private final Repository<Prescription, String> prescriptions;
    private final Repository<StockItem, String> stock;
    private final EventBus events;
    private final Clock clock;

    public DispensingService(Repository<Prescription, String> prescriptions,
            Repository<StockItem, String> stock,
            EventBus events,
            Clock clock) {
        this.prescriptions = Objects.requireNonNull(prescriptions, "prescriptions");
        this.stock = Objects.requireNonNull(stock, "stock");
        this.events = Objects.requireNonNull(events, "events");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public OperationResult<Prescription> dispense(String prescriptionId, Map<String, Integer> quantities) {
        if (prescriptionId == null || prescriptionId.isBlank()) {
            return OperationResult.failure(ResultCode.VALIDATION_ERROR, "prescription id is required");
        }
        if (quantities == null || quantities.isEmpty()) {
            return OperationResult.failure(ResultCode.VALIDATION_ERROR, "no quantities were entered");
        }
        Prescription prescription = prescriptions.findById(prescriptionId).orElse(null);
        if (prescription == null) {
            return OperationResult.failure(ResultCode.NOT_FOUND, "no prescription " + prescriptionId);
        }
        if (prescription.isClosed()) {
            return OperationResult.failure(ResultCode.ALREADY_EXISTS,
                    "prescription " + prescriptionId + " is already " + prescription.getStatus());
        }

        // First pass: check every line, change nothing yet.
        Map<String, Integer> applied = new LinkedHashMap<>();
        Map<String, StockItem> shelves = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> entry : quantities.entrySet()) {
            String medicationCode = entry.getKey();
            Integer units = entry.getValue();
            if (medicationCode == null || medicationCode.isBlank()) {
                return OperationResult.failure(ResultCode.VALIDATION_ERROR, "a medication code is missing");
            }
            if (units == null || units <= 0) {
                return OperationResult.failure(ResultCode.VALIDATION_ERROR,
                        "quantity for " + medicationCode + " must be positive");
            }
            PrescriptionItem line = prescription.findItem(medicationCode);
            if (line == null) {
                return OperationResult.failure(ResultCode.VALIDATION_ERROR,
                        "prescription " + prescriptionId + " has no line for " + medicationCode);
            }
            if (line.remaining() == 0) {
                return OperationResult.failure(ResultCode.ALREADY_EXISTS,
                        medicationCode + " is already fully dispensed");
            }
            StockItem shelf = stock.findById(medicationCode).orElse(null);
            if (shelf == null) {
                return OperationResult.failure(ResultCode.NOT_FOUND, "no stock row for " + medicationCode);
            }
            int needed = Math.min(units, line.remaining());
            if (shelf.available() < needed) {
                return OperationResult.failure(ResultCode.NOT_SUFFICIENT_STOCK,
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
        return OperationResult.success(prescription,
                "prescription " + prescription.getId() + " is now " + prescription.getStatus());
    }

    public OperationResult<Prescription> reject(String prescriptionId, String reason) {
        if (prescriptionId == null || prescriptionId.isBlank()) {
            return OperationResult.failure(ResultCode.VALIDATION_ERROR, "prescription id is required");
        }
        if (reason == null || reason.isBlank()) {
            return OperationResult.failure(ResultCode.VALIDATION_ERROR, "a reason is required");
        }
        Prescription prescription = prescriptions.findById(prescriptionId).orElse(null);
        if (prescription == null) {
            return OperationResult.failure(ResultCode.NOT_FOUND, "no prescription " + prescriptionId);
        }
        if (prescription.isClosed()) {
            return OperationResult.failure(ResultCode.ALREADY_EXISTS,
                    "prescription " + prescriptionId + " is already " + prescription.getStatus());
        }
        try {
            prescription.reject(reason);
        } catch (IllegalStateException | IllegalArgumentException refusal) {
            return OperationResult.failure(ResultCode.NOT_AUTHORIZED, refusal.getMessage());
        }
        prescriptions.save(prescription);
        return OperationResult.success(prescription, "prescription " + prescription.getId() + " was rejected");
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
