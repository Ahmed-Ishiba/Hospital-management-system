/*
 * LimitGuardDecorator.java - the safety net around the discount chain.
 * It compares the discounted total with the undiscounted one; if the discount is larger than
 * maxDiscount it throws DiscountLimitException, and it never lets the total go below zero.
 */
package careflow.domain.billing.pricing;

import careflow.domain.billing.Invoice;

import java.math.*;
import java.util.*;

public final class LimitGuardDecorator implements PriceCalculator {

    private final PriceCalculator base;
    private final PriceCalculator discounted;
    private final BigDecimal maxDiscount;

    public LimitGuardDecorator(PriceCalculator base, PriceCalculator discounted, BigDecimal maxDiscount) {
        this.base = Objects.requireNonNull(base, "base");
        this.discounted = Objects.requireNonNull(discounted, "discounted");
        this.maxDiscount = requireMoney(maxDiscount, "max discount");
    }

    @Override
    public BigDecimal total(Invoice invoice) {
        BigDecimal gross = base.total(invoice).setScale(2, RoundingMode.HALF_UP);
        BigDecimal net = discounted.total(invoice).setScale(2, RoundingMode.HALF_UP);
        BigDecimal discount = gross.subtract(net);
        if (discount.compareTo(maxDiscount) > 0) {
            throw new DiscountLimitException(maxDiscount, discount);
        }
        if (net.signum() < 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return net;
    }

    public BigDecimal getMaxDiscount() {
        return maxDiscount;
    }

    private static BigDecimal requireMoney(BigDecimal value, String field) {
        if (value == null || value.signum() < 0) {
            throw new IllegalArgumentException(field + " must be zero or positive");
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}