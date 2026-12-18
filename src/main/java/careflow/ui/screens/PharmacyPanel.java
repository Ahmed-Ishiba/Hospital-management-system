/*
 * PharmacyPanel.java - the pharmacy screen, split into two tabs.
 * "Medication & stock" lists the catalogue with stock counts and LOW flags, and lets you add
 * a medicine or receive stock. "Prescriptions" lists open prescriptions, shows the lines of
 * the selected one, and lets you dispense per-line quantities or reject it with a reason.
 * It refreshes itself when StockLow and PrescriptionDispensed events arrive on the EventBus.
 */
package careflow.ui.screens;

import careflow.core.validation.OperationResult;
import careflow.domain.pharmacy.*;
import careflow.persistence.Repository;
import careflow.platform.EventBus;
import careflow.service.DispensingService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.util.*;
import java.util.List;

public final class PharmacyPanel extends JPanel {

    private static final Color ALERT = new Color(0xB0, 0x1C, 0x1C);

    private final Repository<Medication, String> medications;
    private final Repository<StockItem, String> stock;
    private final DispensingService dispensing;
    private final EventBus events;

    // Shelf tab
    private final DefaultTableModel stockModel = readOnlyModel(
            "Code", "Medication", "Form", "Strength", "Unit price", "In stock", "Reorder at", "Status");
    private final JTable stockTable = new JTable(stockModel);

    // Prescriptions tab
    private final DefaultTableModel rxModel = readOnlyModel(
            "Prescription", "Patient", "Appointment", "Status", "Units left");
    private final JTable rxTable = new JTable(rxModel);

    private final DefaultTableModel linesModel = new DefaultTableModel(
            new Object[] { "Medication", "Requested", "Dispensed", "Remaining", "Dispense now" }, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return column == 4;
        }
    };
    private final JTable linesTable = new JTable(linesModel);

    private List<Prescription> openPrescriptions = new ArrayList<>();
    private final List<PrescriptionItem> currentLines = new ArrayList<>();

    public PharmacyPanel(Repository<Medication, String> medications, Repository<StockItem, String> stock,
            DispensingService dispensing, EventBus events) {
        this.medications = Objects.requireNonNull(medications, "medications");
        this.stock = Objects.requireNonNull(stock, "stock");
        this.dispensing = Objects.requireNonNull(dispensing, "dispensing");
        this.events = Objects.requireNonNull(events, "events");

        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(10, 10, 10, 10));

        stockTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        stockTable.setRowHeight(24);
        stockTable.setFillsViewportHeight(true);
        stockTable.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                    boolean focused, int row, int column) {
                Component cell = super.getTableCellRendererComponent(
                        table, value, selected, focused, row, column);
                boolean low = "LOW".equals(table.getValueAt(row, 7));
                cell.setForeground(low ? ALERT : table.getForeground());
                return cell;
            }
        });

        rxTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        rxTable.setRowHeight(24);
        rxTable.setFillsViewportHeight(true);
        rxTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                showLines();
            }
        });

        linesTable.setRowHeight(24);
        linesTable.setFillsViewportHeight(true);

        add(buildTabs(), BorderLayout.CENTER);

        events.subscribe(StockLow.class, event -> SwingUtilities.invokeLater(this::refreshStock));
        events.subscribe(PrescriptionDispensed.class,
                event -> SwingUtilities.invokeLater(this::refreshPrescriptions));

        refreshStock();
        refreshPrescriptions();
    }

    /**
     * Re-reads both tables; call after another screen changes stock or
     * prescriptions.
     */
    public void refresh() {
        refreshStock();
        refreshPrescriptions();
    }

    private JTabbedPane buildTabs() {
        JTabbedPane tabs = new JTabbedPane();

        JPanel shelf = new JPanel(new BorderLayout(0, 8));
        shelf.add(new JScrollPane(stockTable), BorderLayout.CENTER);
        JButton addMedicationButton = new JButton("New medication...");
        addMedicationButton.addActionListener(event -> addMedication());
        JButton receiveButton = new JButton("Receive stock...");
        receiveButton.addActionListener(event -> receiveStock());
        JPanel shelfButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        shelfButtons.add(addMedicationButton);
        shelfButtons.add(receiveButton);
        shelf.add(shelfButtons, BorderLayout.SOUTH);
        tabs.addTab("Medication & stock", shelf);

        JPanel prescriptions = new JPanel(new BorderLayout());
        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.add(new JScrollPane(rxTable), BorderLayout.CENTER);
        JButton dispenseButton = new JButton("Dispense");
        dispenseButton.addActionListener(event -> dispenseSelected());
        JButton rejectButton = new JButton("Reject...");
        rejectButton.addActionListener(event -> rejectSelected());
        JPanel rxButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rxButtons.add(rejectButton);
        rxButtons.add(dispenseButton);
        top.add(rxButtons, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                top, new JScrollPane(linesTable));
        split.setResizeWeight(0.55);
        prescriptions.add(split, BorderLayout.CENTER);
        tabs.addTab("Prescriptions", prescriptions);

        return tabs;
    }

    // ---------------------------------------------------------------- shelf

    private void refreshStock() {
        stockModel.setRowCount(0);
        List<Medication> catalogue = new ArrayList<>(medications.findAll());
        catalogue.sort(Comparator.comparing(Medication::getCode));
        for (Medication medication : catalogue) {
            StockItem item = stock.findById(medication.getCode()).orElse(null);
            int quantity = item == null ? 0 : item.available();
            int reorder = item == null ? 0 : item.getReorderLevel();
            String status = item != null && item.isLow() ? "LOW" : "OK";
            stockModel.addRow(new Object[] {
                    medication.getCode(), medication.getName(), medication.getForm(),
                    medication.getStrength(), medication.getUnitPrice().toPlainString(),
                    quantity, reorder, status });
        }
    }

    private void addMedication() {
        JTextField codeField = new JTextField(10);
        JTextField nameField = new JTextField(14);
        JTextField formField = new JTextField(10);
        JTextField strengthField = new JTextField(10);
        JTextField priceField = new JTextField(8);
        JTextField openingField = new JTextField("0", 6);
        JTextField reorderField = new JTextField("0", 6);

        JPanel form = new JPanel(new GridLayout(7, 2, 6, 6));
        form.add(new JLabel("Code"));
        form.add(codeField);
        form.add(new JLabel("Name"));
        form.add(nameField);
        form.add(new JLabel("Form"));
        form.add(formField);
        form.add(new JLabel("Strength"));
        form.add(strengthField);
        form.add(new JLabel("Unit price"));
        form.add(priceField);
        form.add(new JLabel("Opening stock"));
        form.add(openingField);
        form.add(new JLabel("Reorder level"));
        form.add(reorderField);

        int choice = JOptionPane.showConfirmDialog(this, form, "New medication",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            String code = codeField.getText().trim();
            Medication medication = new Medication(code, nameField.getText(), formField.getText(),
                    strengthField.getText(), new BigDecimal(priceField.getText().trim()));
            if (medications.findById(medication.getCode()).isPresent()) {
                showMessage("A medication with code " + medication.getCode() + " already exists.");
                return;
            }
            StockItem item = new StockItem(medication.getCode(),
                    parseWhole(openingField.getText(), "Opening stock"),
                    parseWhole(reorderField.getText(), "Reorder level"));
            medications.save(medication);
            stock.save(item);
            refreshStock();
        } catch (NumberFormatException invalid) {
            showMessage("Unit price must be a number like 12.50.");
        } catch (IllegalArgumentException invalid) {
            showMessage(invalid.getMessage());
        }
    }

    private void receiveStock() {
        int row = stockTable.getSelectedRow();
        if (row < 0) {
            showMessage("Select a medication in the table first.");
            return;
        }
        String code = (String) stockModel.getValueAt(row, 0);
        StockItem existing = stock.findById(code).orElse(null);

        JTextField quantityField = new JTextField(6);
        JTextField reorderField = new JTextField(
                String.valueOf(existing == null ? 0 : existing.getReorderLevel()), 6);
        JPanel form = new JPanel(new GridLayout(2, 2, 6, 6));
        form.add(new JLabel("Units received"));
        form.add(quantityField);
        form.add(new JLabel("Reorder level"));
        form.add(reorderField);

        int choice = JOptionPane.showConfirmDialog(this, form, "Receive stock - " + code,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            int units = parseWhole(quantityField.getText(), "Units received");
            int reorder = parseWhole(reorderField.getText(), "Reorder level");
            StockItem item = existing == null ? new StockItem(code, 0, reorder) : existing;
            item.setReorderLevel(reorder);
            if (units > 0) {
                item.receive(units);
            }
            stock.save(item);
            refreshStock();
        } catch (NumberFormatException invalid) {
            showMessage("Quantities must be whole numbers.");
        } catch (IllegalArgumentException | ArithmeticException invalid) {
            showMessage(invalid.getMessage());
        }
    }

    // -------------------------------------------------------- prescriptions

    private void refreshPrescriptions() {
        if (rxTable.isEditing()) {
            rxTable.getCellEditor().stopCellEditing();
        }
        String selectedId = selectedPrescriptionId();
        openPrescriptions = dispensing.open();
        rxModel.setRowCount(0);
        for (Prescription prescription : openPrescriptions) {
            rxModel.addRow(new Object[] {
                    prescription.getId(), prescription.getPatientId(), prescription.getAppointmentId(),
                    prescription.getStatus().name(), prescription.remaining() });
        }
        int restore = -1;
        if (selectedId != null) {
            for (int i = 0; i < openPrescriptions.size(); i++) {
                if (openPrescriptions.get(i).getId().equals(selectedId)) {
                    restore = i;
                    break;
                }
            }
        }
        if (restore < 0 && !openPrescriptions.isEmpty()) {
            restore = 0;
        }
        if (restore >= 0) {
            rxTable.getSelectionModel().setSelectionInterval(restore, restore);
        }
        showLines();
    }

    private String selectedPrescriptionId() {
        int row = rxTable.getSelectedRow();
        if (row < 0 || row >= openPrescriptions.size()) {
            return null;
        }
        return openPrescriptions.get(row).getId();
    }

    private Prescription selectedPrescription() {
        int row = rxTable.getSelectedRow();
        if (row < 0 || row >= openPrescriptions.size()) {
            return null;
        }
        return openPrescriptions.get(row);
    }

    private void showLines() {
        linesModel.setRowCount(0);
        currentLines.clear();
        Prescription prescription = selectedPrescription();
        if (prescription == null) {
            return;
        }
        for (PrescriptionItem item : prescription.getItems()) {
            currentLines.add(item);
            Medication medication = medications.findById(item.getMedicationCode()).orElse(null);
            String label = medication == null
                    ? item.getMedicationCode()
                    : item.getMedicationCode() + " " + medication.getName();
            int remaining = item.remaining();
            linesModel.addRow(new Object[] {
                    label, item.getRequested(), item.getDispensed(), remaining,
                    remaining > 0 ? remaining : 0 });
        }
    }

    private void dispenseSelected() {
        Prescription prescription = selectedPrescription();
        if (prescription == null) {
            showMessage("Select a prescription first.");
            return;
        }
        if (linesTable.isEditing()) {
            linesTable.getCellEditor().stopCellEditing();
        }
        Map<String, Integer> quantities = new LinkedHashMap<>();
        for (int i = 0; i < currentLines.size(); i++) {
            Object raw = linesModel.getValueAt(i, 4);
            int units;
            try {
                String text = raw == null ? "" : raw.toString().trim();
                units = text.isEmpty() ? 0 : Integer.parseInt(text);
            } catch (NumberFormatException invalid) {
                showMessage("Dispense quantities must be whole numbers.");
                return;
            }
            if (units < 0) {
                showMessage("Dispense quantities cannot be negative.");
                return;
            }
            if (units > 0) {
                quantities.put(currentLines.get(i).getMedicationCode(), units);
            }
        }
        if (quantities.isEmpty()) {
            showMessage("Enter at least one quantity to dispense.");
            return;
        }
        OperationResult<Prescription> result = dispensing.dispense(prescription.getId(), quantities);
        if (!result.ok()) {
            showMessage(result.message());
            return;
        }
        refreshPrescriptions();
        JOptionPane.showMessageDialog(this,
                "Prescription " + prescription.getId() + " is now " + result.value().getStatus() + ".",
                "Pharmacy", JOptionPane.INFORMATION_MESSAGE);
    }

    private void rejectSelected() {
        Prescription prescription = selectedPrescription();
        if (prescription == null) {
            showMessage("Select a prescription first.");
            return;
        }
        String reason = JOptionPane.showInputDialog(this,
                "Reason for rejecting " + prescription.getId() + ":",
                "Reject prescription", JOptionPane.QUESTION_MESSAGE);
        if (reason == null) {
            return;
        }
        OperationResult<Prescription> result = dispensing.reject(prescription.getId(), reason);
        if (!result.ok()) {
            showMessage(result.message());
            return;
        }
        refreshPrescriptions();
    }

    // --------------------------------------------------------------- helpers

    private void showMessage(String message) {
        JOptionPane.showMessageDialog(this, message, "Pharmacy", JOptionPane.WARNING_MESSAGE);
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