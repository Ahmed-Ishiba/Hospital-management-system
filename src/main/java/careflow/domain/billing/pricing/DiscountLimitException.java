/*
 * DiscountLimitException.java - thrown when the discount on an invoice is bigger than the allowed limit.
 * The service catches it and turns it into ResultCode.DISCOUNT_LIMIT so the screen can show the reason.
 */
package careflow.domain.billing.pricing;

import java.math.BigDecimal;

public final class DiscountLimitException extends RuntimeException {

    private final BigDecimal limit;
    private final BigDecimal requested;

    public DiscountLimitException(BigDecimal limit, BigDecimal requested) {
        super("discount of " + requested + " exceeds the limit of " + limit);
        this.limit = limit;
        this.requested = requested;
    }

    public BigDecimal getLimit() {
        return limit;
    }

    public BigDecimal getRequested() {
        return requested;
    }
}