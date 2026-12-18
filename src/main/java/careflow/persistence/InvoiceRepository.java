package careflow.persistence;

import careflow.core.exception.PersistenceException;
import careflow.domain.billing.Invoice;
import careflow.domain.billing.InvoiceItem;
import careflow.domain.billing.Payment;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;

/**
 * Custom repository for Invoice that loads items and payments from separate CSV files.
 */
public class InvoiceRepository extends FileRepository<Invoice, String> {

    private final Path itemsFile;
    private final Path paymentsFile;
    private final Repository<Payment, String> paymentRepository;

    public InvoiceRepository(
            Path invoicesFile,
            Path itemsFile,
            Path paymentsFile,
            Serializer<Invoice> serializer,
            StorageAdapter storage,
            Function<Invoice, String> idExtractor,
            Repository<Payment, String> paymentRepository) {

        super(invoicesFile, serializer, storage, idExtractor);
        this.itemsFile = itemsFile;
        this.paymentsFile = paymentsFile;
        this.paymentRepository = paymentRepository;
        // The parent constructor already called load() while these fields were still null.
        loadAndAttachItemsAndPayments();
    }

    @Override
    protected void load() {
        super.load();
        if (itemsFile != null && paymentsFile != null) {
            loadAndAttachItemsAndPayments();
        }
    }

    private void loadAndAttachItemsAndPayments() {
        // Load invoice items
        Map<String, List<InvoiceItem>> itemsByInvoice = new HashMap<>();
        if (Files.exists(itemsFile)) {
            try {
                List<String> lines = Files.readAllLines(itemsFile, StandardCharsets.UTF_8);
                if (!lines.isEmpty()) {
                    // Skip header
                    for (int i = 1; i < lines.size(); i++) {
                        String line = lines.get(i).trim();
                        if (line.isEmpty()) continue;
                        String[] fields = line.split(",");
                        if (fields.length != 4) continue;

                        String invoiceId = fields[0];
                        String description = fields[1];
                        int quantity = Integer.parseInt(fields[2]);
                        BigDecimal unitPrice = new BigDecimal(fields[3]);

                        InvoiceItem item = new InvoiceItem(description, quantity, unitPrice);
                        itemsByInvoice.computeIfAbsent(invoiceId, k -> new ArrayList<>()).add(item);
                    }
                }
            } catch (Exception e) {
                throw new PersistenceException("Could not load invoice items: " + itemsFile, e);
            }
        }

        // Load payments
        Map<String, List<Payment>> paymentsByInvoice = new HashMap<>();
        if (Files.exists(paymentsFile)) {
            try {
                List<String> lines = Files.readAllLines(paymentsFile, StandardCharsets.UTF_8);
                if (!lines.isEmpty()) {
                    // Skip header
                    DateTimeFormatter formatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
                    for (int i = 1; i < lines.size(); i++) {
                        String line = lines.get(i).trim();
                        if (line.isEmpty()) continue;
                        String[] fields = line.split(",");
                        if (fields.length != 6) continue;

                        String id = fields[0];
                        String invoiceId = fields[1];
                        BigDecimal amount = new BigDecimal(fields[2]);
                        Payment.Method method = Payment.Method.valueOf(fields[3]);
                        String reference = fields[4];
                        LocalDateTime paidAt = LocalDateTime.parse(fields[5], formatter);

                        Payment payment = new Payment(id, invoiceId, amount, method, reference, paidAt);
                        paymentsByInvoice.computeIfAbsent(invoiceId, k -> new ArrayList<>()).add(payment);
                    }
                }
            } catch (Exception e) {
                throw new PersistenceException("Could not load payments: " + paymentsFile, e);
            }
        }

        // Rebuild invoices with their items and payments
        Map<String, Invoice> rebuilt = new LinkedHashMap<>();
        for (Invoice inv : findAll()) {
            List<InvoiceItem> items = itemsByInvoice.getOrDefault(inv.getId(), new ArrayList<>());
            List<Payment> payments = paymentsByInvoice.getOrDefault(inv.getId(), new ArrayList<>());
            Invoice rebuiltInv = new Invoice(
                    inv.getId(),
                    inv.getPatientId(),
                    inv.getStatus(),
                    inv.getCreatedAt(),
                    items,
                    payments
            );
            rebuilt.put(inv.getId(), rebuiltInv);
        }

        // Replace the entities map
        try {
            java.lang.reflect.Field entitiesField = FileRepository.class.getDeclaredField("entities");
            entitiesField.setAccessible(true);
            @SuppressWarnings("unchecked")
            Map<String, Invoice> entitiesMap = (Map<String, Invoice>) entitiesField.get(this);
            entitiesMap.clear();
            entitiesMap.putAll(rebuilt);
        } catch (Exception e) {
            throw new PersistenceException("Could not rebuild invoices", e);
        }
    }

    @Override
    protected void persist() {
        super.persist();
        persistItems();
        persistPayments();
    }

    private void persistItems() {
        try {
            List<String> lines = new ArrayList<>();
            lines.add("invoiceId,description,quantity,unitPrice");

            for (Invoice invoice : findAll()) {
                for (InvoiceItem item : invoice.getItems()) {
                    lines.add(String.join(",",
                            invoice.getId(),
                            item.getDescription(),
                            Integer.toString(item.getQuantity()),
                            item.getUnitPrice().toPlainString()));
                }
            }

            Files.write(itemsFile, lines, StandardCharsets.UTF_8);

        } catch (Exception e) {
            throw new PersistenceException("Could not write invoice items: " + itemsFile, e);
        }
    }

    private void persistPayments() {
        try {
            List<String> lines = new ArrayList<>();
            lines.add("id,invoiceId,amount,method,reference,paidAt");

            for (Invoice invoice : findAll()) {
                for (Payment payment : invoice.getPayments()) {
                    lines.add(String.join(",",
                            payment.getId(),
                            payment.getInvoiceId(),
                            payment.getAmount().toPlainString(),
                            payment.getMethod().name(),
                            payment.getReference(),
                            payment.getPaidAt().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)));
                }
            }

            Files.write(paymentsFile, lines, StandardCharsets.UTF_8);

        } catch (Exception e) {
            throw new PersistenceException("Could not write payments: " + paymentsFile, e);
        }
    }
}