## Dev notes

This folder is the billing side of the system: the invoice (`Invoice`), its charge lines
(`InvoiceItem`), a payment against it (`Payment`), the `PaymentReceived` event, and the
pricing chain in `pricing/`. The pricing chain is the only place that knows about discounts.

for the pricing chain (`Invoice.total(calculator)`) this is how it works
```
        Invoice.total(pricing)
                |
                v
     LimitGuardDecorator         compares undiscounted vs discounted total;
                |                discount > maxDiscount -> throws DiscountLimitException
                |                (the service turns it into DISCOUNT_LIMIT)
                v
     DiscountDecorator (5%)      each decorator takes its rate off the result it wraps
                |                10% then 5% = 14.5% off, order matters
                v
     DiscountDecorator (10%)
                |
                v
     BasePriceCalculator         sum of InvoiceItem.amount() = sum of quantity x unitPrice
```

for recording a payment (`PaymentService.pay`) this is how it works
```
   BillingPanel -> PaymentDialog -> pay(invoiceId, amount, method, reference)
                |
                v
          validate input: amount > 0, method set, card/insurance has reference
                |
          invoice exists? --- not found -------------------------> NOT_FOUND
                |
          invoice.isClosed()? --- already paid -------------------> INVOICE_PAID
                |
          reference already used? (cash has none, skipped) -------> DUPLICATE_REFERENCE
                |
          balance = invoice.balance(pricing) -- DiscountLimitException -> DISCOUNT_LIMIT
                |
          amount > balance? --- overpaid -------------------------> OVERPAYMENT
                |
                v
          new Payment(IdGenerator.next("PAY"), ..., Clock.now())
                |
          invoice.recordPayment(payment, pricing)
                |     adds payment, recomputes status UNPAID / PARTIALLY_PAID / PAID
                |
                +--> payments.save(payment)     <-- saved first so the money trail survives
                +--> invoices.save(invoice)
                +--> publish PaymentReceived
                |
                v
          OperationResult.ok(payment)
```

Notes
- `Invoice.total(...)` and `balance(...)` are always asked from the `PriceCalculator`;
  the invoice itself doesn't store a total and never adds money up.
- `InvoiceItem.amount()` is computed on demand (quantity x unitPrice, rounded to 2 decimals)
  so it can never drift from the line.
- `Payment` is immutable; a wrong payment is corrected with another entry, never edited.
- Money is `BigDecimal` everywhere and compared with `compareTo`, never with `==` or `equals`.
- `Invoice.addItem` is refused once any payment exists, and a `PAID` invoice is closed.
- `BillingPanel` only shows invoices and calls `PaymentService`; `PaymentDialog` only
  collects the form and shows the refusal message when `pay()` returns `ok == false`.
