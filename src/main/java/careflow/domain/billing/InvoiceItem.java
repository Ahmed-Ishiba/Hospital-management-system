/*
 * InvoiceItem.java - one charge line on an invoice: description, quantity and unit price.
 * Values are validated at construction, and amount() is always computed on demand so the
 * line total can never drift from quantity x unitPrice.
 */
package careflow.domain.billing;

import java.math.*;

public final class InvoiceItem {
    private final String description;
    private final int quantity;
    private final BigDecimal unitPrice;

    public InvoiceItem(String description, int quantity, BigDecimal unitPrice) {
        this.description = requireText(description, "description");
        this.quantity = requirePositive(quantity, "quantity");
        this.unitPrice = requireMoney(unitPrice, "unitPrice");
    }

    public String getDescription() {
        return description;
    }

    public int getQuantity() {
        return quantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public BigDecimal amount() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " cannot be null or empty");
        }
        return value;
    }

    private static int requirePositive(int value, String fieldName) {
        if (value <= 0) {
            throw new IllegalArgumentException(fieldName + " must be positive");
        }
        return value;
    }

    private static BigDecimal requireMoney(BigDecimal value, String field) {
        if (value == null || value.signum() < 0) {
            throw new IllegalArgumentException(field + " must be zero or positive");
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public String toString() {
        return description + " x" + quantity + " = " + amount();
    }
}