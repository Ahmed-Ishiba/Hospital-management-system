/*
 * PaymentReceived.java - event published after PaymentService records a payment.
 * Carries payment, invoice and amount details plus whether the invoice is now fully paid,
 * so the dashboard and activity log can refresh without polling.
 */
package careflow.domain.billing;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentReceived(
        String paymentId,
        String invoiceId,
        BigDecimal amount,
        boolean invoicePaid,
        LocalDateTime at) {
}