/*
 * PaymentService.java - records a payment against an invoice.
 * pay() validates the amount, method, reference and remaining balance first, then saves the
 * Payment, lets Invoice.recordPayment() update the invoice status, and publishes PaymentReceived.
 * Every refusal the cashier can fix comes back as an OperationResult (OVERPAYMENT,
 * DUPLICATE_REFERENCE, INVOICE_PAID, ...) instead of an exception.
 */
package careflow.service;

import careflow.core.validation.OperationResult;
import careflow.core.validation.ResultCode;
import careflow.domain.billing.Invoice;
import careflow.domain.billing.Payment;
import careflow.domain.billing.PaymentReceived;
import careflow.domain.billing.pricing.DiscountLimitException;
import careflow.domain.billing.pricing.PriceCalculator;
import careflow.persistence.Repository;
import careflow.platform.Clock;
import careflow.platform.EventBus;
import careflow.platform.IdGenerator;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class PaymentService {

    private final Repository<Invoice, String> invoices;
    private final Repository<Payment, String> payments;
    private final PriceCalculator pricing;
    private final IdGenerator ids;
    private final EventBus events;
    private final Clock clock;

    public PaymentService(Repository<Invoice, String> invoices,
            Repository<Payment, String> payments,
            PriceCalculator pricing,
            IdGenerator ids,
            EventBus events,
            Clock clock) {
        this.invoices = Objects.requireNonNull(invoices, "invoices");
        this.payments = Objects.requireNonNull(payments, "payments");
        this.pricing = Objects.requireNonNull(pricing, "pricing");
        this.ids = Objects.requireNonNull(ids, "ids");
        this.events = Objects.requireNonNull(events, "events");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /** Records one payment and moves the invoice towards PAID. */
    public OperationResult<Payment> pay(String invoiceId, BigDecimal amount,
            Payment.Method method, String reference) {
        if (invoiceId == null || invoiceId.isBlank()) {
            return OperationResult.failure(ResultCode.VALIDATION_ERROR, "invoice id is required");
        }
        if (amount == null || amount.signum() <= 0) {
            return OperationResult.failure(ResultCode.INVALID_AMOUNT, "amount must be greater than zero");
        }
        if (method == null) {
            return OperationResult.failure(ResultCode.VALIDATION_ERROR, "payment method is required");
        }
        String usedReference = reference == null ? "" : reference.trim();
        if (method != Payment.Method.CASH && usedReference.isEmpty()) {
            return OperationResult.failure(ResultCode.VALIDATION_ERROR,
                    method + " payments need a reference");
        }

        Invoice invoice = invoices.findById(invoiceId).orElse(null);
        if (invoice == null) {
            return OperationResult.failure(ResultCode.NOT_FOUND, "no invoice " + invoiceId);
        }
        if (invoice.isClosed()) {
            return OperationResult.failure(ResultCode.INVOICE_PAID, "invoice " + invoiceId + " is already paid");
        }
        if (!usedReference.isEmpty() && referenceTaken(usedReference)) {
            return OperationResult.failure(ResultCode.DUPLICATE_REFERENCE,
                    "reference " + usedReference + " has already been used");
        }

        BigDecimal balance;
        try {
            balance = invoice.balance(pricing);
        } catch (DiscountLimitException refusal) {
            return OperationResult.failure(ResultCode.DISCOUNT_LIMIT, refusal.getMessage());
        }
        if (amount.compareTo(balance) > 0) {
            return OperationResult.failure(ResultCode.OVERPAYMENT,
                    "amount " + amount + " exceeds the balance of " + balance);
        }

        Payment payment = new Payment(ids.next("PAY"), invoice.getId(), amount, method,
                usedReference, clock.now());
        try {
            invoice.recordPayment(payment, pricing);
        } catch (IllegalStateException refusal) {
            return OperationResult.failure(ResultCode.INVALID_TRANSITION, refusal.getMessage());
        }

        payments.save(payment);
        invoices.save(invoice);

        events.publish(new PaymentReceived(payment.getId(), invoice.getId(), payment.getAmount(),
                invoice.isClosed(), payment.getPaidAt()));
        return OperationResult.success(payment, "payment " + payment.getId() + " recorded");
    }

    /** What is still owed, with discounts applied. */
    public OperationResult<BigDecimal> balanceOf(String invoiceId) {
        Invoice invoice = invoiceId == null ? null : invoices.findById(invoiceId).orElse(null);
        if (invoice == null) {
            return OperationResult.failure(ResultCode.NOT_FOUND, "no invoice " + invoiceId);
        }
        try {
            return OperationResult.success(invoice.balance(pricing), "balance for invoice " + invoiceId);
        } catch (DiscountLimitException refusal) {
            return OperationResult.failure(ResultCode.DISCOUNT_LIMIT, refusal.getMessage());
        }
    }

    /** Everything already paid on one invoice, oldest first. */
    public List<Payment> paymentsOf(String invoiceId) {
        List<Payment> result = new ArrayList<>();
        if (invoiceId == null || invoiceId.isBlank()) {
            return result;
        }
        for (Payment payment : payments.findAll()) {
            if (payment.getInvoiceId().equals(invoiceId)) {
                result.add(payment);
            }
        }
        return result;
    }

    /** Invoices the cashier still has to collect on. */
    public List<Invoice> open() {
        List<Invoice> result = new ArrayList<>();
        for (Invoice invoice : invoices.findAll()) {
            if (!invoice.isClosed()) {
                result.add(invoice);
            }
        }
        return result;
    }

    private boolean referenceTaken(String reference) {
        for (Payment payment : payments.findAll()) {
            if (payment.hasReference() && payment.getReference().equalsIgnoreCase(reference)) {
                return true;
            }
        }
        return false;
    }
}
