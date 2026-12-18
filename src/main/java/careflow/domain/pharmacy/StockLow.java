/*
 * StockLow.java - event published when a shelf drops to or below its reorder level.
 * Tells whoever is listening (like the pharmacy screen) that this medicine needs restocking.
 */
package careflow.domain.pharmacy;

public record StockLow(String medicationCode, int available, int reorderLevel) {
}