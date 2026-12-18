/*
 * PriceCalculator.java - the pricing contract: given an invoice, return its total.
 * The invoice knows nothing about discounts; the calculator (or a decorated chain of them)
 * decides the final price.
 */
package careflow.domain.billing.pricing;

import careflow.domain.billing.Invoice;

import java.math.*;

public interface PriceCalculator {

    BigDecimal total(Invoice invoice);
}