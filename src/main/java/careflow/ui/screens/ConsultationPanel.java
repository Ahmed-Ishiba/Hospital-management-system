/*
 * ConsultationPanel.java - the doctor's consultation screen.
 * Loads a patient header and history, collects vitals, diagnosis, tests and structured
 * prescription lines, and hands the completed visit to the injected CompleteVisitHandler.
 */
package careflow.ui.screens;

import careflow.domain.care.Consultation;
import careflow.service.ConsultationService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class ConsultationPanel extends JPanel {

    public interface CompleteVisitHandler {
        void completeVisit(
                String appointmentId,
                String diagnosis,
                List<String> vitals,
                List<String> tests,
                List<String> prescriptionItems);
    }

    private final ConsultationService consultationService;
    private final CompleteVisitHandler completeVisitHandler;

    // Patient Header
    private final JTextField appointmentIdField = new JTextField(10);
    private final JTextField patientIdField = new JTextField(10);
    private final JTextField doctorIdField = new JTextField(10);
    private final JLabel patientHeaderLabel = new JLabel("Patient: - | Appointment: - | Doctor: -");

    // Clinical Workspace
    private final JTextArea vitalsArea = new JTextArea(2, 22);
    private final JTextArea diagnosisArea = new JTextArea(2, 22);
    private final JTextArea testsArea = new JTextArea(2, 22);

    // Structured Prescription Lines (Medication Code + Quantity)
    private final JTextField medCodeField = new JTextField(10);
    private final JTextField medQtyField = new JTextField("1", 5);
    private final DefaultTableModel rxLinesModel = new DefaultTableModel(
            new Object[] { "Medication Code", "Quantity" }, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable rxLinesTable = new JTable(rxLinesModel);

    // History & Actions
    private final JTextArea historyArea = new JTextArea(12, 24);
    private final JButton completeVisitBtn = new JButton("Complete Visit");

    public ConsultationPanel(ConsultationService consultationService, CompleteVisitHandler completeVisitHandler) {
        this.consultationService = Objects.requireNonNull(consultationService, "consultationService must not be null");
        this.completeVisitHandler = Objects.requireNonNull(completeVisitHandler,
                "completeVisitHandler must not be null");

        setLayout(new BorderLayout(0, 8));
        setBorder(new EmptyBorder(10, 10, 10, 10));

        historyArea.setEditable(false);

        rxLinesTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        rxLinesTable.setRowHeight(24);
        rxLinesTable.setFillsViewportHeight(true);

        add(buildHeaderSection(), BorderLayout.NORTH);
        add(buildCenterSection(), BorderLayout.CENTER);
        add(buildBottomSection(), BorderLayout.SOUTH);
    }

    /**
     * Reloads current patient's consultation history; called by MainFrame when
     * switching screens.
     */
    public void refresh() {
        String patientId = patientIdField.getText().trim();
        if (!patientId.isEmpty()) {
            refreshHistory(patientId);
        }
    }

    private JPanel buildHeaderSection() {
        JPanel wrapper = new JPanel(new BorderLayout(0, 4));
        wrapper.setBorder(BorderFactory.createTitledBorder("Patient Header"));

        JPanel inputs = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        inputs.add(new JLabel("Appointment ID:"));
        inputs.add(appointmentIdField);

        inputs.add(new JLabel("Patient ID:"));
        inputs.add(patientIdField);

        inputs.add(new JLabel("Doctor ID:"));
        inputs.add(doctorIdField);

        JButton loadBtn = new JButton("Load Patient");
        loadBtn.addActionListener(e -> handleLoadPatient());
        inputs.add(loadBtn);

        wrapper.add(inputs, BorderLayout.NORTH);
        wrapper.add(patientHeaderLabel, BorderLayout.SOUTH);
        return wrapper;
    }

    private JSplitPane buildCenterSection() {
        JPanel workspace = new JPanel();
        workspace.setLayout(new BoxLayout(workspace, BoxLayout.Y_AXIS));
        workspace.setBorder(BorderFactory.createTitledBorder("Consultation Workspace"));

        workspace.add(wrapField("Vitals (one per line, e.g. BP 120/80):", new JScrollPane(vitalsArea)));
        workspace.add(Box.createVerticalStrut(6));
        workspace.add(wrapField("Diagnosis (Required):", new JScrollPane(diagnosisArea)));
        workspace.add(Box.createVerticalStrut(6));
        workspace.add(wrapField("Tests (one per line):", new JScrollPane(testsArea)));
        workspace.add(Box.createVerticalStrut(6));
        workspace.add(buildPrescriptionSection());

        JPanel historyPanel = new JPanel(new BorderLayout());
        historyPanel.setBorder(BorderFactory.createTitledBorder("Medical History"));
        historyPanel.add(new JScrollPane(historyArea), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, workspace, historyPanel);
        split.setResizeWeight(0.62);
        return split;
    }

    private JPanel buildPrescriptionSection() {
        JPanel panel = new JPanel(new BorderLayout(0, 4));
        panel.setBorder(BorderFactory.createTitledBorder("Prescription Lines"));

        JPanel addRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        addRow.add(new JLabel("Medication Code:"));
        addRow.add(medCodeField);
        addRow.add(new JLabel("Qty:"));
        addRow.add(medQtyField);

        JButton addLineBtn = new JButton("Add");
        addLineBtn.addActionListener(e -> handleAddPrescriptionLine());
        JButton removeLineBtn = new JButton("Remove");
        removeLineBtn.addActionListener(e -> handleRemovePrescriptionLine());

        addRow.add(addLineBtn);
        addRow.add(removeLineBtn);

        JScrollPane tableScroll = new JScrollPane(rxLinesTable);
        tableScroll.setPreferredSize(new Dimension(280, 95));

        panel.add(addRow, BorderLayout.NORTH);
        panel.add(tableScroll, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildBottomSection() {
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        completeVisitBtn.addActionListener(e -> handleCompleteVisit());
        bottom.add(completeVisitBtn);
        return bottom;
    }

    private JPanel wrapField(String title, Component component) {
        JPanel panel = new JPanel(new BorderLayout(0, 2));
        panel.add(new JLabel(title), BorderLayout.NORTH);
        panel.add(component, BorderLayout.CENTER);
        return panel;
    }

    private void handleAddPrescriptionLine() {
        String code = medCodeField.getText().trim();
        String qtyText = medQtyField.getText().trim();

        if (code.isEmpty()) {
            showMessage("Enter a medication code (e.g. MED-01).");
            return;
        }

        int qty;
        try {
            qty = Integer.parseInt(qtyText);
            if (qty <= 0) {
                showMessage("Quantity must be greater than zero.");
                return;
            }
        } catch (NumberFormatException ex) {
            showMessage("Quantity must be a whole number.");
            return;
        }

        // If the medication code already exists, accumulate quantity
        for (int i = 0; i < rxLinesModel.getRowCount(); i++) {
            String existingCode = String.valueOf(rxLinesModel.getValueAt(i, 0));
            if (existingCode.equalsIgnoreCase(code)) {
                int existingQty = Integer.parseInt(String.valueOf(rxLinesModel.getValueAt(i, 1)));
                rxLinesModel.setValueAt(existingQty + qty, i, 1);
                medCodeField.setText("");
                medQtyField.setText("1");
                return;
            }
        }

        rxLinesModel.addRow(new Object[] { code, qty });
        medCodeField.setText("");
        medQtyField.setText("1");
    }

    private void handleRemovePrescriptionLine() {
        int row = rxLinesTable.getSelectedRow();
        if (row < 0) {
            showMessage("Select a prescription line to remove.");
            return;
        }
        rxLinesModel.removeRow(row);
    }

    private void handleLoadPatient() {
        String appointmentId = appointmentIdField.getText().trim();
        String patientId = patientIdField.getText().trim();
        String doctorId = doctorIdField.getText().trim();

        patientHeaderLabel.setText(
                "Patient: " + (patientId.isEmpty() ? "-" : patientId)
                        + " | Appointment: " + (appointmentId.isEmpty() ? "-" : appointmentId)
                        + " | Doctor: " + (doctorId.isEmpty() ? "-" : doctorId));

        if (patientId.isEmpty()) {
            historyArea.setText("Enter Patient ID to load history.");
            return;
        }

        refreshHistory(patientId);
    }

    private void handleCompleteVisit() {
        String appointmentId = appointmentIdField.getText().trim();
        String diagnosis = diagnosisArea.getText().trim();
        List<String> vitals = parseLines(vitalsArea.getText());
        List<String> tests = parseLines(testsArea.getText());
        List<String> prescriptionItems = collectPrescriptionItems();

        if (appointmentId.isEmpty()) {
            showMessage("Appointment ID is required.");
            return;
        }
        if (diagnosis.isEmpty()) {
            showMessage("Diagnosis is required before completing the visit.");
            return;
        }

        completeVisitBtn.setEnabled(false);
        try {
            completeVisitHandler.completeVisit(
                    appointmentId,
                    diagnosis,
                    vitals,
                    tests,
                    prescriptionItems);
            JOptionPane.showMessageDialog(this,
                    "Visit completed for appointment " + appointmentId + ".",
                    "Consultation", JOptionPane.INFORMATION_MESSAGE);
            clearInputs();

            String patientId = patientIdField.getText().trim();
            if (!patientId.isEmpty()) {
                refreshHistory(patientId);
            }
        } catch (RuntimeException ex) {
            showMessage(ex.getMessage());
        } finally {
            completeVisitBtn.setEnabled(true);
        }
    }

    private List<String> collectPrescriptionItems() {
        List<String> items = new ArrayList<>();
        for (int i = 0; i < rxLinesModel.getRowCount(); i++) {
            String code = String.valueOf(rxLinesModel.getValueAt(i, 0)).trim();
            String qty = String.valueOf(rxLinesModel.getValueAt(i, 1)).trim();
            items.add(code + ":" + qty);
        }
        return items;
    }

    private void refreshHistory(String patientId) {
        List<Consultation> visits = consultationService.history(patientId);
        if (visits.isEmpty()) {
            historyArea.setText("No previous consultations for patient: " + patientId);
            return;
        }

        StringBuilder sb = new StringBuilder();
        for (Consultation visit : visits) {
            sb.append("ID: ").append(visit.getId())
                    .append(" | Diagnosis: ").append(visit.getDiagnosis())
                    .append("\nVitals: ").append(visit.getVitals())
                    .append("\nTests: ").append(visit.getTests())
                    .append("\n------------------------------\n");
        }
        historyArea.setText(sb.toString());
    }

    private void clearInputs() {
        vitalsArea.setText("");
        diagnosisArea.setText("");
        testsArea.setText("");
        medCodeField.setText("");
        medQtyField.setText("1");
        rxLinesModel.setRowCount(0);
    }

    private List<String> parseLines(String text) {
        List<String> lines = new ArrayList<>();
        if (text == null || text.isBlank()) {
            return lines;
        }
        for (String line : text.split("\\R")) {
            if (!line.isBlank()) {
                lines.add(line.trim());
            }
        }
        return lines;
    }

    private void showMessage(String message) {
        JOptionPane.showMessageDialog(this, message, "Consultation", JOptionPane.WARNING_MESSAGE);
    }
}