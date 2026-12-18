/*
 * Invoice.java - one bill for a patient: the charges (InvoiceItem) and the payments made (Payment).
 * The total is never stored; it is always asked from a PriceCalculator, so discounts stay outside
 * the invoice. The status follows the money: UNPAID -> PARTIALLY_PAID -> PAID, and a PAID invoice
 * is closed (lines can no longer be added and no further payment fits).
 */
package careflow.domain.billing;

import careflow.domain.billing.pricing.PriceCalculator;

import java.math.*;
import java.time.LocalDateTime;
import java.util.*;

public final class Invoice {
    public enum Status {
        UNPAID, PARTIALLY_PAID, PAID
    }

    private final String id;
    private final String patientId;
    private final List<InvoiceItem> items = new ArrayList<>();
    private final List<Payment> payments = new ArrayList<>();
    private final LocalDateTime createdAt;
    private Status status;

    public Invoice(String id, String patientId, LocalDateTime createdAt) {
        this.id = requireText(id, "invoice id");
        this.patientId = requireText(patientId, "patient id");
        this.createdAt = Objects.requireNonNull(createdAt, "created at");
        this.status = Status.UNPAID;
    }

    public Invoice(String id, String patientId, Status status, LocalDateTime createdAt,
            List<InvoiceItem> items, List<Payment> payments) {
        this.id = requireText(id, "invoice id");
        this.patientId = requireText(patientId, "patient id");
        this.status = Objects.requireNonNull(status, "status");
        this.createdAt = Objects.requireNonNull(createdAt, "created at");
        for (InvoiceItem item : Objects.requireNonNull(items, "items")) {
            this.items.add(Objects.requireNonNull(item, "item"));
        }
        for (Payment payment : Objects.requireNonNull(payments, "payments")) {
            this.payments.add(Objects.requireNonNull(payment, "payment"));
        }
    }

    public String getId() {
        return id;
    }

    public String getPatientId() {
        return patientId;
    }

    public Status getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public List<InvoiceItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public List<Payment> getPayments() {
        return Collections.unmodifiableList(payments);
    }

    public boolean isPaid() {
        return status == Status.PAID;
    }

    /** True once the invoice is fully paid and nothing else may change. */
    public boolean isClosed() {
        return status == Status.PAID;
    }

    public void addItem(InvoiceItem item) {
        Objects.requireNonNull(item, "item");
        if (!payments.isEmpty()) {
            throw new IllegalStateException(
                    "invoice " + id + " already has payments and cannot take new lines");
        }
        items.add(item);
    }

    public BigDecimal total(PriceCalculator calc) {
        Objects.requireNonNull(calc, "calculator");
        return calc.total(this);
    }

    public BigDecimal paid() {
        return payments.stream().map(Payment::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal balance(PriceCalculator calc) {
        return total(calc).subtract(paid());
    }

    public void recordPayment(Payment payment, PriceCalculator calc) {
        Objects.requireNonNull(payment, "payment");
        Objects.requireNonNull(calc, "calculator");
        if (!id.equals(payment.getInvoiceId())) {
            throw new IllegalArgumentException(
                    "payment " + payment.getId() + " belongs to invoice " + payment.getInvoiceId());
        }
        if (status == Status.PAID) {
            throw new IllegalStateException("invoice " + id + " is already paid");
        }
        BigDecimal balance = balance(calc);
        if (payment.getAmount().compareTo(balance) > 0) {
            throw new IllegalStateException(
                    "payment of " + payment.getAmount() + " exceeds the balance of " + balance);
        }
        payments.add(payment);
        refreshStatus(calc);
    }

    private void refreshStatus(PriceCalculator calculator) {
        BigDecimal total = total(calculator);
        BigDecimal paid = paid();
        if (paid.signum() == 0) {
            status = Status.UNPAID;
        } else if (paid.compareTo(total) >= 0) {
            status = Status.PAID;
        } else {
            status = Status.PARTIALLY_PAID;
        }
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }

    @Override
    public String toString() {
        return id + " " + status + " paid " + paid();
    }
}