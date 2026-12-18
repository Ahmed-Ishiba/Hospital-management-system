/*
 * DashboardCard.java - the overview shown first in MainFrame.
 * Four KPI cards summarise open prescriptions, unpaid invoices, low-stock items and money
 * collected today. Two tables list low-stock shelves and the recent activity feed.
 * It subscribes to StockLow, PrescriptionDispensed and PaymentReceived on the EventBus.
 */
package careflow.ui;

import careflow.domain.billing.Invoice;
import careflow.domain.billing.Payment;
import careflow.domain.billing.PaymentReceived;
import careflow.domain.pharmacy.Medication;
import careflow.domain.pharmacy.PrescriptionDispensed;
import careflow.domain.pharmacy.StockItem;
import careflow.domain.pharmacy.StockLow;
import careflow.platform.ActivityEntry;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class DashboardCard extends JPanel {

    private static final Color PAGE_BG = new Color(0xF1, 0xF5, 0xF9);
    private static final Color TEXT_DARK = new Color(0x0F, 0x17, 0x2A);
    private static final Color TEXT_MUTED = new Color(0x64, 0x74, 0x8B);
    private static final Color BORDER = new Color(0xE2, 0xE8, 0xF0);
    private static final Color ACCENT = new Color(0x25, 0x63, 0xEB);
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private final MainFrame.Services services;

    private final JLabel openPrescriptionsValue = valueLabel();
    private final JLabel unpaidInvoicesValue = valueLabel();
    private final JLabel lowStockValue = valueLabel();
    private final JLabel revenueValue = valueLabel();

    private final DefaultTableModel lowStockModel =
            readOnlyModel("Code", "Medication", "Available", "Reorder at");
    private final DefaultTableModel activityModel =
            readOnlyModel("Time", "Actor", "Action", "Details");
    private final JTable lowStockTable = new JTable(lowStockModel);
    private final JTable activityTable = new JTable(activityModel);
    private final JLabel lowStockEmpty = new JLabel("No low-stock items.");
    private final JLabel activityEmpty = new JLabel("No recent activity yet.");

    DashboardCard(MainFrame.Services services) {
        this.services = services;

        setLayout(new BorderLayout(0, 14));
        setBackground(PAGE_BG);
        setBorder(new EmptyBorder(16, 16, 16, 16));
        add(buildKpiRow(), BorderLayout.NORTH);
        add(buildTablesRow(), BorderLayout.CENTER);

        services.events().subscribe(StockLow.class, event -> SwingUtilities.invokeLater(this::refresh));
        services.events().subscribe(PrescriptionDispensed.class,
                event -> SwingUtilities.invokeLater(this::refresh));
        services.events().subscribe(PaymentReceived.class,
                event -> SwingUtilities.invokeLater(this::refresh));
        refresh();
    }

    void refresh() {
        openPrescriptionsValue.setText(String.valueOf(services.dispensing().open().size()));
        unpaidInvoicesValue.setText(String.valueOf(services.payments().open().size()));

        Map<String, Medication> medicationsByCode = new HashMap<>();
        for (Medication medication : services.medications().findAll()) {
            medicationsByCode.put(medication.getCode(), medication);
        }

        List<StockItem> lowStock = new ArrayList<>();
        for (StockItem item : services.stock().findAll()) {
            if (item.isLow()) {
                lowStock.add(item);
            }
        }
        lowStock.sort(Comparator.comparing(StockItem::getMedicationCode));
        lowStockModel.setRowCount(0);
        for (StockItem item : lowStock) {
            Medication medication = medicationsByCode.get(item.getMedicationCode());
            lowStockModel.addRow(new Object[] {
                    item.getMedicationCode(),
                    medication == null ? "-" : medication.getName(),
                    item.available(),
                    item.getReorderLevel() });
        }
        lowStockValue.setText(String.valueOf(lowStock.size()));
        lowStockEmpty.setVisible(lowStock.isEmpty());

        BigDecimal collected = BigDecimal.ZERO;
        for (Invoice invoice : services.invoices().findAll()) {
            for (Payment payment : invoice.getPayments()) {
                if (payment.getPaidAt().toLocalDate().equals(services.clock().today())) {
                    collected = collected.add(payment.getAmount());
                }
            }
        }
        revenueValue.setText(collected.setScale(2, RoundingMode.HALF_UP).toPlainString());

        activityModel.setRowCount(0);
        List<ActivityEntry> recent = services.activityLog().recent(8);
        for (ActivityEntry entry : recent) {
            activityModel.addRow(new Object[] {
                    entry.timestamp().format(TIME_FORMAT),
                    entry.actor(),
                    entry.action(),
                    entry.details() });
        }
        activityEmpty.setVisible(recent.isEmpty());
    }

    private JPanel buildKpiRow() {
        JPanel row = new JPanel(new GridLayout(1, 4, 12, 12));
        row.setOpaque(false);
        row.add(kpiCard("Open prescriptions", openPrescriptionsValue, ACCENT));
        row.add(kpiCard("Unpaid invoices", unpaidInvoicesValue, new Color(0x0D, 0x94, 0x88)));
        row.add(kpiCard("Low-stock items", lowStockValue, new Color(0xDC, 0x26, 0x26)));
        row.add(kpiCard("Collected today", revenueValue, new Color(0x7C, 0x3A, 0xED)));
        return row;
    }

    private JPanel kpiCard(String caption, JLabel value, Color accent) {
        JPanel card = new JPanel(new BorderLayout(0, 6));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                new EmptyBorder(12, 14, 12, 14)));

        JLabel label = new JLabel(caption);
        label.setFont(new Font("SansSerif", Font.PLAIN, 12));
        label.setForeground(TEXT_MUTED);
        value.setFont(new Font("SansSerif", Font.BOLD, 26));
        value.setForeground(accent);

        card.add(label, BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildTablesRow() {
        JPanel row = new JPanel(new GridLayout(1, 2, 12, 12));
        row.setOpaque(false);
        row.add(tableCard("Low stock alerts", lowStockTable, lowStockEmpty));
        row.add(tableCard("Recent activity", activityTable, activityEmpty));
        return row;
    }

    private JPanel tableCard(String title, JTable table, JLabel emptyLabel) {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                new EmptyBorder(12, 12, 12, 12)));

        JLabel heading = new JLabel(title);
        heading.setFont(new Font("SansSerif", Font.BOLD, 14));
        heading.setForeground(TEXT_DARK);
        card.add(heading, BorderLayout.NORTH);

        table.setRowHeight(24);
        table.setFillsViewportHeight(true);
        table.setEnabled(false);
        card.add(new JScrollPane(table), BorderLayout.CENTER);

        emptyLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        emptyLabel.setForeground(TEXT_MUTED);
        emptyLabel.setBorder(new EmptyBorder(4, 2, 0, 2));
        card.add(emptyLabel, BorderLayout.SOUTH);
        return card;
    }

    private static JLabel valueLabel() {
        return new JLabel("0");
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
