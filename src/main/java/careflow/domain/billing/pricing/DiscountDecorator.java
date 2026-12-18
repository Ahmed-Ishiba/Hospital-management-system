/*
 * DiscountDecorator.java - a decorator that takes a percentage off whatever calculator it wraps.
 * Discounts stack by wrapping one around another: each applies its rate to the previous result,
 * so 10% then 5% is 14.5% off. Use DiscountDecorator.percent(base, rate) for a plain rate.
 */
package careflow.domain.billing.pricing;

import careflow.domain.billing.Invoice;

import java.math.*;
import java.util.*;

public abstract class DiscountDecorator implements PriceCalculator {

    private final PriceCalculator inner;
    private final BigDecimal rate;

    protected DiscountDecorator(PriceCalculator inner, BigDecimal rate) {
        this.inner = Objects.requireNonNull(inner, "inner");
        this.rate = requireRate(rate);
    }

    public static DiscountDecorator percent(PriceCalculator inner, BigDecimal rate) {
        return new PercentDiscount(inner, rate);
    }

    public PriceCalculator inner() {
        return inner;
    }

    public BigDecimal rate() {
        return rate;
    }

    @Override
    public BigDecimal total(Invoice invoice) {
        BigDecimal gross = inner.total(invoice);
        BigDecimal net = gross.multiply(BigDecimal.ONE.subtract(rate));
        if (net.signum() < 0) {
            net = BigDecimal.ZERO;
        }
        return net.setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal discountOn(Invoice invoice) {
        return inner.total(invoice).subtract(total(invoice)).setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal requireRate(BigDecimal rate) {
        if (rate == null || rate.signum() < 0 || rate.compareTo(BigDecimal.ONE) > 0) {
            throw new IllegalArgumentException("discount rate must be between 0 and 1");
        }
        return rate;
    }

    private static final class PercentDiscount extends DiscountDecorator {

        private PercentDiscount(PriceCalculator inner, BigDecimal rate) {
            super(inner, rate);
        }
    }
}