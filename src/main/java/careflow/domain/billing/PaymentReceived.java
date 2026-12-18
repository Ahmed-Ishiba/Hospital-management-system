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