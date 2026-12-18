package careflow.platform;

// Collects recent application activity for the dashboard.

import careflow.domain.billing.PaymentReceived;
import careflow.domain.pharmacy.PrescriptionDispensed;
import careflow.domain.pharmacy.StockLow;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class ActivityLog {

    private final Clock clock;
    private final List<ActivityEntry> entries = new ArrayList<>();

    public ActivityLog(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public ActivityLog(EventBus eventBus, Clock clock) {
        this(clock);

        Objects.requireNonNull(eventBus, "eventBus");

        eventBus.subscribe(
                PaymentReceived.class,
                this::onPaymentReceived
        );

        eventBus.subscribe(
                PrescriptionDispensed.class,
                this::onPrescriptionDispensed
        );

        eventBus.subscribe(
                StockLow.class,
                this::onStockLow
        );
    }

    public synchronized void record(
            String actor,
            String action,
            String details) {

        if (action == null || action.isBlank()) {
            throw new IllegalArgumentException(
                    "Activity action cannot be empty"
            );
        }

        entries.add(new ActivityEntry(
                clock.now(),
                actor == null || actor.isBlank() ? "System" : actor,
                action,
                details == null ? "" : details
        ));
    }

    public synchronized List<ActivityEntry> recent(int limit) {
        if (limit < 0) {
            throw new IllegalArgumentException(
                    "Limit cannot be negative"
            );
        }

        int start = Math.max(0, entries.size() - limit);

        List<ActivityEntry> result =
                new ArrayList<>(entries.subList(start, entries.size()));

        Collections.reverse(result);

        return result;
    }

    public synchronized int size() {
        return entries.size();
    }

    public synchronized void clear() {
        entries.clear();
    }

    private void onPaymentReceived(PaymentReceived event) {
        record(
                "System",
                "Payment received",
                "Payment " + event.paymentId()
                        + " for invoice " + event.invoiceId()
                        + ": " + event.amount()
        );
    }

    private void onPrescriptionDispensed(PrescriptionDispensed event) {
        record(
                "System",
                "Prescription dispensed",
                "Prescription " + event.prescriptionId()
        );
    }

    private void onStockLow(StockLow event) {
        record(
                "System",
                "Low stock warning",
                event.medicationCode()
                        + " has " + event.available()
                        + " available; reorder level is "
                        + event.reorderLevel()
        );
    }
}