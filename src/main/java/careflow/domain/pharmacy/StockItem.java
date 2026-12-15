/*
 * CareFlow - Smart Hospital Management System
 * OWNER: Member D - pharmacy, prescriptions and billing
 *
 * TODO(D): implement this file.
 * - fields: medicationCode, quantity, reorderLevel
 * - take(int) refuses to go below zero; receive(int); isLow(); available()
 * Keep the rules in the owner's module; do not edit files owned by other members.
 */
package careflow.domain.pharmacy;

public final class StockItem {
    private final String medicationCode;
    private int quantity;
    private int reorderLevel;

    public StockItem(String medicationCode, int quantity, int reorderLevel) {
        this.medicationCode = requireCode(medicationCode, "medicationCode");
        this.quantity = requireCount(quantity, "quantity");
        this.reorderLevel = requireCount(reorderLevel, "reorderLevel");
    }

    public String getMedicationCode() {
        return medicationCode;
    }

    public int getQuantity() {
        return quantity;
    }

    public int getReorderLevel() {
        return reorderLevel;
    }

    public void setReorderLevel(int newReorderLevel) {
        this.reorderLevel = requireCount(newReorderLevel, "newReorderLevel");
    }

    public void take(int amount) {
        int newQuantity = this.quantity - requireCount(amount, "amount");
        if (newQuantity < 0) {
            throw new IllegalArgumentException("Cannot take more than available quantity.");
        }
        this.quantity = newQuantity;
    }

    public void receive(int amount) {
        this.quantity += requireCount(amount, "amount");
    }

    public boolean isLow() {
        return this.quantity <= this.reorderLevel;
    }

    public boolean has(int units) {
        return this.quantity >= units;
    }

    private static String requireCode(String code, String fieldName) {
        if (code == null || code.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " cannot be null or empty.");
        }
        return code;
    }

    private static int requireCount(int count, String fieldName) {
        if (count < 0) {
            throw new IllegalArgumentException(fieldName + " cannot be negative.");
        }
        return count;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof StockItem stock && medicationCode.equals(stock.medicationCode);
    }

    @Override
    public int hashCode() {
        return medicationCode.hashCode();
    }

    @Override
    public String toString() {
        return medicationCode + " x" + quantity + (isLow() ? " (low)" : "");
    }
}