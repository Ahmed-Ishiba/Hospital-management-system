
package careflow.domain.billing.pricing;

import careflow.domain.billing.Invoice;
import careflow.domain.billing.InvoiceItem;

import java.math.*;
import java.util.*;

public final class BasePriceCalculator implements PriceCalculator {

    @Override
    public BigDecimal total(Invoice invoice) {
        Objects.requireNonNull(invoice, "invoice");
        BigDecimal sum = BigDecimal.ZERO;
        for (InvoiceItem item : invoice.getItems()) {
            sum = sum.add(item.amount());
        }
        return sum.setScale(2, RoundingMode.HALF_UP);
    }
}