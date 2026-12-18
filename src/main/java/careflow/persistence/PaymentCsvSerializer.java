package careflow.persistence;

import careflow.domain.billing.Payment;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class PaymentCsvSerializer implements Serializer<Payment> {

    private static final String HEADER =
            "id,invoiceId,amount,method,reference,paidAt";

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    @Override
    public String header() {
        return HEADER;
    }

    @Override
    public String toRow(Payment payment) {
        return CsvFormat.encode(
                payment.getId(),
                payment.getInvoiceId(),
                payment.getAmount().toPlainString(),
                payment.getMethod().name(),
                payment.getReference(),
                payment.getPaidAt().format(FORMATTER)
        );
    }

    @Override
    public Payment fromRow(String row) {
        List<String> fields = CsvFormat.decode(row);

        if (fields.size() != 6) {
            throw new IllegalArgumentException(
                    "Expected 6 payment fields, got " + fields.size()
            );
        }

        return new Payment(
                fields.get(0),
                fields.get(1),
                new BigDecimal(fields.get(2)),
                Payment.Method.valueOf(fields.get(3)),
                fields.get(4),
                LocalDateTime.parse(fields.get(5), FORMATTER)
        );
    }
}