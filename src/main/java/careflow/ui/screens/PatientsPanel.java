/*
 * CareFlow - Smart Hospital Management System
 * OWNER: Member B - patients, doctors, departments and appointments
 *
 * PatientsPanel.java - searchable patient table with active/inactive filter
 * and actions: register, edit, deactivate, open record.
 */
package careflow.ui.screens;

import careflow.core.validation.OperationResult;
import careflow.domain.people.Patient;
import careflow.service.PatientService;
import careflow.ui.components.DataTable;
import careflow.ui.dialogs.PatientFormDialog;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.List;

public final class PatientsPanel extends JPanel {

    private static final String[] COLUMNS = { "ID", "Name", "Phone", "Birth Date", "Status", "Address",
            "Emergency Contact" };

    private final PatientService service;
    private final DataTable table;
    private final JTextField searchField = new JTextField(20);
    private final JComboBox<String> statusFilter = new JComboBox<>(new String[] { "All", "Active", "Inactive" });
    private final JButton registerButton = new JButton("Register");
    private final JButton editButton = new JButton("Edit");
    private final JButton deactivateButton = new JButton("Deactivate");
    private final JButton activateButton = new JButton("Activate");

    public PatientsPanel(PatientService service) {
        this.service = service;
        this.table = new DataTable(COLUMNS);
        buildUI();
        refresh();
    }

    private void buildUI() {
        setLayout(new BorderLayout(0, 8));
        setBorder(new EmptyBorder(12, 12, 12, 12));
        setBackground(new Color(0xF1, 0xF5, 0xF9));

        // Toolbar
        JPanel toolbar = new JPanel(new BorderLayout(8, 0));
        toolbar.setOpaque(false);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        left.add(new JLabel("Search:"));
        left.add(searchField);
        left.add(new JLabel("Status:"));
        left.add(statusFilter);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        right.add(activateButton);
        right.add(deactivateButton);
        right.add(editButton);
        right.add(registerButton);

        toolbar.add(left, BorderLayout.WEST);
        toolbar.add(right, BorderLayout.EAST);

        add(toolbar, BorderLayout.NORTH);
        add(table, BorderLayout.CENTER);

        // Actions
        registerButton.addActionListener(this::onRegister);
        editButton.addActionListener(this::onEdit);
        deactivateButton.addActionListener(this::onDeactivate);
        activateButton.addActionListener(this::onActivate);

        searchField.addActionListener(e -> refresh());
        searchField.registerKeyboardAction(
                e -> refresh(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0),
                JComponent.WHEN_FOCUSED);
        statusFilter.addActionListener(e -> refresh());

        table.getTable().getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateButtonStates();
            }
        });

        updateButtonStates();
    }

    private void updateButtonStates() {
        boolean hasSelection = table.getSelectedModelRow() != -1;
        editButton.setEnabled(hasSelection);
        Patient selected = getSelectedPatient();
        if (selected != null) {
            deactivateButton.setEnabled(selected.isActive());
            activateButton.setEnabled(!selected.isActive());
        } else {
            deactivateButton.setEnabled(false);
            activateButton.setEnabled(false);
        }
    }

    private Patient getSelectedPatient() {
        int row = table.getSelectedModelRow();
        if (row == -1) {
            return null;
        }
        String id = (String) table.getValueAt(row, 0);
        return service.find(id).orElse(null);
    }

    public void refresh() {
        String query = searchField.getText().trim();
        String status = (String) statusFilter.getSelectedItem();

        List<Patient> patients = service.search(query);

        if ("Active".equals(status)) {
            patients = patients.stream().filter(Patient::isActive).toList();
        } else if ("Inactive".equals(status)) {
            patients = patients.stream().filter(p -> !p.isActive()).toList();
        }

        table.getModel().setRowCount(0);
        for (Patient patient : patients) {
            table.addRow(
                    patient.getId(),
                    patient.getName(),
                    patient.getPhone(),
                    patient.getBirthDate().toString(),
                    patient.isActive() ? "Active" : "Inactive",
                    patient.getAddress(),
                    patient.getEmergencyContact());
        }
        updateButtonStates();
    }

    private void onRegister(ActionEvent event) {
        PatientFormDialog dialog = new PatientFormDialog(SwingUtilities.getWindowAncestor(this), service, null);
        dialog.setVisible(true);
        if (dialog.wasSaved()) {
            refresh();
            JOptionPane.showMessageDialog(this,
                    "Patient " + dialog.saved().getId() + " registered.",
                    "Success", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void onEdit(ActionEvent event) {
        Patient patient = getSelectedPatient();
        if (patient == null) {
            return;
        }
        PatientFormDialog dialog = new PatientFormDialog(SwingUtilities.getWindowAncestor(this), service, patient);
        dialog.setVisible(true);
        if (dialog.wasSaved()) {
            refresh();
            JOptionPane.showMessageDialog(this,
                    "Patient " + dialog.saved().getId() + " updated.",
                    "Success", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void onDeactivate(ActionEvent event) {
        Patient patient = getSelectedPatient();
        if (patient == null) {
            return;
        }
        int choice = JOptionPane.showConfirmDialog(this,
                "Deactivate patient " + patient.getId() + " (" + patient.getName() + ")?\n" +
                        "The record will be kept for history but new bookings will be blocked.",
                "Deactivate Patient", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        OperationResult<Patient> result = service.deactivate(patient.getId());
        if (result.ok()) {
            refresh();
            JOptionPane.showMessageDialog(this, result.message(), "Success", JOptionPane.INFORMATION_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(this, result.message(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void onActivate(ActionEvent event) {
        Patient patient = getSelectedPatient();
        if (patient == null) {
            return;
        }
        OperationResult<Patient> result = service.activate(patient.getId());
        if (result.ok()) {
            refresh();
            JOptionPane.showMessageDialog(this, result.message(), "Success", JOptionPane.INFORMATION_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(this, result.message(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}