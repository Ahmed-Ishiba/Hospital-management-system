/*
 * Payment.java - one immutable payment recorded against an invoice.
 * Carries the amount, method (CASH, CARD, INSURANCE), an optional reference (required for
 * non-cash methods by PaymentService) and when it was paid; identity is the payment id.
 */
package careflow.domain.billing;

import java.math.*;
import java.time.LocalDateTime;
import java.util.*;

public final class Payment {
    public enum Method {
        CASH, CARD, INSURANCE
    }

    private final String id;
    private final String invoiceId;
    private final BigDecimal amount;
    private final Method method;
    private final String reference;
    private final LocalDateTime paidAt;

    public Payment(String id, String invoiceId, BigDecimal amount, Method method, String reference, LocalDateTime paidAt) {
        this.id = requireText(id, "id");
        this.invoiceId = requireText(invoiceId, "invoiceId");
        this.amount = requirePositive(amount, "amount");
        this.method = Objects.requireNonNull(method, "method cannot be null");
        this.reference = reference == null ? "" : reference.trim();
        this.paidAt = Objects.requireNonNull(paidAt, "paidAt cannot be null");
    }

    public String getId() {
        return id;
    }

    public String getInvoiceId() {
        return invoiceId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public Method getMethod() {
        return method;
    }

    public String getReference() {
        return reference;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public boolean hasReference() {
        return !reference.isEmpty();
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " cannot be null or empty");
        }
        return value;
    }

    private static BigDecimal requirePositive(BigDecimal value, String field) {
        if (value == null || value.signum() <= 0) {
            throw new IllegalArgumentException(field + " must be positive");
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Payment payment && id.equals(payment.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return id + " " + amount + " " + method;
    }

}