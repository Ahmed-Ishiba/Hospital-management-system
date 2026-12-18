/*
 * BillingPanel.java - the billing screen: invoice list on top, the selected invoice's
 * lines and payments below. The cashier can create an invoice, add a charge line, and open
 * PaymentDialog to record a payment. Totals and balances always come from the injected
 * PriceCalculator, never from the panel's own arithmetic; it refreshes on PaymentReceived.
 */
package careflow.ui.screens;

import careflow.domain.billing.Invoice;
import careflow.domain.billing.InvoiceItem;
import careflow.domain.billing.Payment;
import careflow.domain.billing.PaymentReceived;
import careflow.domain.billing.pricing.DiscountLimitException;
import careflow.domain.billing.pricing.PriceCalculator;
import careflow.persistence.Repository;
import careflow.platform.Clock;
import careflow.platform.EventBus;
import careflow.platform.IdGenerator;
import careflow.service.PaymentService;
import careflow.ui.dialogs.PaymentDialog;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;

public final class BillingPanel extends JPanel {

    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final Repository<Invoice, String> invoices;
    private final PaymentService payments;
    private final PriceCalculator pricing;
    private final EventBus events;
    private final IdGenerator ids;
    private final Clock clock;

    private final DefaultTableModel invoiceModel = readOnlyModel(
            "Invoice", "Patient", "Status", "Total", "Paid", "Balance", "Created");
    private final JTable invoiceTable = new JTable(invoiceModel);

    private final DefaultTableModel itemModel = readOnlyModel(
            "Description", "Qty", "Unit price", "Amount");
    private final JTable itemTable = new JTable(itemModel);

    private final DefaultTableModel paymentModel = readOnlyModel(
            "Payment", "Amount", "Method", "Reference", "Paid at");
    private final JTable paymentTable = new JTable(paymentModel);

    private final JLabel headerLabel = new JLabel("Select an invoice");
    private final JLabel totalsLabel = new JLabel(" ");

    private List<Invoice> listed = new ArrayList<>();

    public BillingPanel(Repository<Invoice, String> invoices, PaymentService payments, PriceCalculator pricing,
            EventBus events, IdGenerator ids, Clock clock) {
        this.invoices = Objects.requireNonNull(invoices, "invoices");
        this.payments = Objects.requireNonNull(payments, "payments");
        this.pricing = Objects.requireNonNull(pricing, "pricing");
        this.events = Objects.requireNonNull(events, "events");
        this.ids = Objects.requireNonNull(ids, "ids");
        this.clock = Objects.requireNonNull(clock, "clock");

        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(10, 10, 10, 10));

        invoiceTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        invoiceTable.setRowHeight(24);
        invoiceTable.setFillsViewportHeight(true);
        invoiceTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                showDetail();
            }
        });

        itemTable.setRowHeight(24);
        itemTable.setFillsViewportHeight(true);
        paymentTable.setRowHeight(24);
        paymentTable.setFillsViewportHeight(true);

        add(buildLayout(), BorderLayout.CENTER);

        events.subscribe(PaymentReceived.class, event -> SwingUtilities.invokeLater(this::refresh));

        refresh();
    }

    /**
     * Re-reads invoices and the selected detail; call after another screen changes
     * billing.
     */
    public void refresh() {
        refreshInvoices();
    }

    private JSplitPane buildLayout() {
        // top: invoice list + new invoice button
        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.add(new JScrollPane(invoiceTable), BorderLayout.CENTER);
        JButton newInvoiceButton = new JButton("New invoice...");
        newInvoiceButton.addActionListener(event -> newInvoice());
        JPanel topButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        topButtons.add(newInvoiceButton);
        top.add(topButtons, BorderLayout.SOUTH);

        // bottom: header, totals, action buttons, then lines | payments
        JPanel detailHeader = new JPanel(new BorderLayout(0, 4));
        detailHeader.add(headerLabel, BorderLayout.NORTH);
        detailHeader.add(totalsLabel, BorderLayout.SOUTH);

        JButton addChargeButton = new JButton("Add charge...");
        addChargeButton.addActionListener(event -> addCharge());
        JButton payButton = new JButton("Record payment...");
        payButton.addActionListener(event -> recordPayment());
        JPanel detailButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        detailButtons.add(addChargeButton);
        detailButtons.add(payButton);

        JPanel detailTop = new JPanel(new BorderLayout(0, 6));
        detailTop.add(detailHeader, BorderLayout.CENTER);
        detailTop.add(detailButtons, BorderLayout.SOUTH);

        JSplitPane tables = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                new JScrollPane(itemTable), new JScrollPane(paymentTable));
        tables.setResizeWeight(0.5);

        JPanel detail = new JPanel(new BorderLayout(0, 8));
        detail.add(detailTop, BorderLayout.NORTH);
        detail.add(tables, BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, top, detail);
        split.setResizeWeight(0.45);
        return split;
    }

    private void refreshInvoices() {
        if (invoiceTable.isEditing()) {
            invoiceTable.getCellEditor().stopCellEditing();
        }
        String selectedId = selectedInvoiceId();
        listed = new ArrayList<>(invoices.findAll());
        listed.sort(Comparator.comparing(Invoice::getCreatedAt).thenComparing(Invoice::getId));
        invoiceModel.setRowCount(0);
        for (Invoice invoice : listed) {
            BigDecimal total = totalOf(invoice);
            BigDecimal balance = balanceOf(invoice);
            invoiceModel.addRow(new Object[] {
                    invoice.getId(), invoice.getPatientId(), invoice.getStatus().name(),
                    total == null ? "limit exceeded" : total.toPlainString(),
                    invoice.paid().toPlainString(),
                    balance == null ? "n/a" : balance.toPlainString(),
                    invoice.getCreatedAt().format(TIMESTAMP) });
        }
        int restore = -1;
        if (selectedId != null) {
            for (int i = 0; i < listed.size(); i++) {
                if (listed.get(i).getId().equals(selectedId)) {
                    restore = i;
                    break;
                }
            }
        }
        if (restore < 0 && !listed.isEmpty()) {
            restore = 0;
        }
        if (restore >= 0) {
            invoiceTable.getSelectionModel().setSelectionInterval(restore, restore);
        }
        showDetail();
    }

    private void showDetail() {
        itemModel.setRowCount(0);
        paymentModel.setRowCount(0);
        Invoice invoice = selectedInvoice();
        if (invoice == null) {
            headerLabel.setText("Select an invoice");
            totalsLabel.setText(" ");
            return;
        }
        headerLabel.setText("Invoice " + invoice.getId() + "  -  patient " + invoice.getPatientId()
                + "  -  " + invoice.getStatus());
        BigDecimal total = totalOf(invoice);
        BigDecimal balance = balanceOf(invoice);
        totalsLabel.setText("Total: " + (total == null ? "limit exceeded" : total.toPlainString())
                + "    Paid: " + invoice.paid().toPlainString()
                + "    Balance: " + (balance == null ? "n/a" : balance.toPlainString()));
        for (InvoiceItem item : invoice.getItems()) {
            itemModel.addRow(new Object[] { item.getDescription(), item.getQuantity(),
                    item.getUnitPrice().toPlainString(), item.amount().toPlainString() });
        }
        for (Payment payment : invoice.getPayments()) {
            paymentModel.addRow(new Object[] { payment.getId(), payment.getAmount().toPlainString(),
                    payment.getMethod().name(), payment.getReference(),
                    payment.getPaidAt().format(TIMESTAMP) });
        }
    }

    private String selectedInvoiceId() {
        int row = invoiceTable.getSelectedRow();
        if (row < 0 || row >= listed.size()) {
            return null;
        }
        return listed.get(row).getId();
    }

    private Invoice selectedInvoice() {
        int row = invoiceTable.getSelectedRow();
        if (row < 0 || row >= listed.size()) {
            return null;
        }
        return listed.get(row);
    }

    private BigDecimal totalOf(Invoice invoice) {
        try {
            return invoice.total(pricing);
        } catch (DiscountLimitException overLimit) {
            return null;
        }
    }

    private BigDecimal balanceOf(Invoice invoice) {
        try {
            return invoice.balance(pricing);
        } catch (DiscountLimitException overLimit) {
            return null;
        }
    }

    // --------------------------------------------------------------- actions

    private void newInvoice() {
        String patientId = JOptionPane.showInputDialog(this,
                "Patient id for the new invoice:", "New invoice", JOptionPane.QUESTION_MESSAGE);
        if (patientId == null) {
            return;
        }
        try {
            Invoice invoice = new Invoice(ids.next("INV"), patientId, clock.now());
            invoices.save(invoice);
            refreshInvoices();
            selectById(invoice.getId());
        } catch (IllegalArgumentException invalid) {
            showMessage(invalid.getMessage());
        }
    }

    private void addCharge() {
        Invoice invoice = selectedInvoice();
        if (invoice == null) {
            showMessage("Select an invoice first.");
            return;
        }
        if (invoice.isClosed()) {
            showMessage("Invoice " + invoice.getId() + " is already paid and cannot take new lines.");
            return;
        }
        JTextField descriptionField = new JTextField(14);
        JTextField quantityField = new JTextField("1", 5);
        JTextField priceField = new JTextField(8);
        JPanel form = new JPanel(new GridLayout(3, 2, 6, 6));
        form.add(new JLabel("Description"));
        form.add(descriptionField);
        form.add(new JLabel("Quantity"));
        form.add(quantityField);
        form.add(new JLabel("Unit price"));
        form.add(priceField);

        int choice = JOptionPane.showConfirmDialog(this, form, "Add charge to " + invoice.getId(),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            InvoiceItem item = new InvoiceItem(descriptionField.getText(),
                    parseWhole(quantityField.getText(), "Quantity"),
                    new BigDecimal(priceField.getText().trim()));
            invoice.addItem(item);
            invoices.save(invoice);
            refreshInvoices();
        } catch (NumberFormatException invalid) {
            showMessage("Unit price must be a number like 25.00.");
        } catch (IllegalArgumentException | IllegalStateException refusal) {
            showMessage(refusal.getMessage());
        }
    }

    private void recordPayment() {
        Invoice invoice = selectedInvoice();
        if (invoice == null) {
            showMessage("Select an invoice first.");
            return;
        }
        if (invoice.isClosed()) {
            showMessage("Invoice " + invoice.getId() + " is already paid.");
            return;
        }
        BigDecimal balance;
        try {
            balance = invoice.balance(pricing);
        } catch (DiscountLimitException overLimit) {
            showMessage(overLimit.getMessage());
            return;
        }
        if (balance.signum() <= 0) {
            showMessage("This invoice has nothing left to pay.");
            return;
        }
        Window owner = SwingUtilities.getWindowAncestor(this);
        PaymentDialog dialog = new PaymentDialog(owner, payments, invoice.getId(), balance);
        dialog.setVisible(true);
        if (dialog.wasRecorded()) {
            Payment payment = dialog.recorded();
            refreshInvoices();
            JOptionPane.showMessageDialog(this,
                    "Payment " + payment.getId() + " of " + payment.getAmount()
                            + " recorded (" + payment.getMethod() + ").",
                    "Billing", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    // --------------------------------------------------------------- helpers

    private void selectById(String invoiceId) {
        for (int i = 0; i < listed.size(); i++) {
            if (listed.get(i).getId().equals(invoiceId)) {
                invoiceTable.getSelectionModel().setSelectionInterval(i, i);
                return;
            }
        }
    }

    private void showMessage(String message) {
        JOptionPane.showMessageDialog(this, message, "Billing", JOptionPane.WARNING_MESSAGE);
    }

    private static int parseWhole(String text, String field) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException invalid) {
            throw new IllegalArgumentException(field + " must be a whole number");
        }
    }

    private static DefaultTableModel readOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }
}