/*
 * PrescriptionDispensed.java - event published after a prescription has been filled.
 * Carries the prescription and patient ids, the units actually handed out per medicine
 * (after clamping to what was still owed) and the moment it happened.
 */
package careflow.domain.pharmacy;

import java.time.LocalDateTime;
import java.util.Map;

public record PrescriptionDispensed(
        String prescriptionId,
        String patientId,
        Map<String, Integer> quantities,
        LocalDateTime at) {

    public PrescriptionDispensed {
        quantities = Map.copyOf(quantities);
    }
}