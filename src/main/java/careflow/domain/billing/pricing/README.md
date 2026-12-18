## Dev notes

This folder is the pricing side of billing: the `PriceCalculator` contract and the
decorator chain that applies discounts with a safety limit.

for the price chain (`Invoice.total(PriceCalculator)`) this is how it works

```
        LimitGuardDecorator(base, discounted, maxDiscount)
                        |
          asks base.total(invoice)       -> undiscounted gross
          asks discounted.total(invoice) -> net after discounts
                        |
          discount = gross - net
                        |
          discount > maxDiscount ? -- yes --> throw DiscountLimitException(limit, requested)
                        |
                        v
          net < 0 ? -> return 0.00 : return net (scale 2, HALF_UP)

        discounted = DiscountDecorator.percent(base, 0.10)
                        |
          net = inner.total(invoice) * (1 - rate)   (clamped at 0)
```

Decorators stack by wrapping: wrapping a 5% decorator around a 10% one gives 14.5% off
because each rate applies to the previous result.

Files

- `PriceCalculator`: `BigDecimal total(Invoice invoice)`.
- `BasePriceCalculator`: sums `InvoiceItem.amount()` for every line.
- `DiscountDecorator`: abstract percentage-off decorator; `percent(inner, rate)` builds one.
- `LimitGuardDecorator`: compares gross and discounted totals, enforces `maxDiscount`.
- `DiscountLimitException`: thrown when the discount is over the allowed limit; the
  services catch it and return `ResultCode.DISCOUNT_LIMIT`.

Notes

- `CareFlowApp` wires `BasePriceCalculator` -> 10% `DiscountDecorator` -> `LimitGuardDecorator`
  with a 500.00 maximum discount.
- Invoices never compute their own totals; they always ask the injected calculator, so
  changing the rules only touches this package and the composition root.
- Rates must be between 0 and 1; invalid rates fail fast in the decorator constructor.
