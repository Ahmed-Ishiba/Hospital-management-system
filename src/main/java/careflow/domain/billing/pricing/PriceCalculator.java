
package careflow.domain.billing.pricing;

import careflow.domain.billing.Invoice;

import java.math.*;

public interface PriceCalculator {

    BigDecimal total(Invoice invoice);
}