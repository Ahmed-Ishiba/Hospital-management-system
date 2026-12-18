/*
 * CareFlow - Smart Hospital Management System
 * OWNER: Member B - patients, doctors, departments and appointments
 *
 * DoctorsPanel.java - doctor table by department, schedule preview,
 * activate/deactivate, add/edit doctors.
 */
package careflow.ui.screens;

import careflow.core.validation.OperationResult;
import careflow.domain.people.Department;
import careflow.domain.people.Doctor;
import careflow.service.DoctorService;
import careflow.ui.components.DataTable;
import careflow.ui.dialogs.DoctorFormDialog;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.time.LocalTime;
import java.util.List;

public final class DoctorsPanel extends JPanel {

    private static final String[] COLUMNS = { "ID", "Name", "Department", "Specialty", "Fee", "Schedule", "Status" };

    private final DoctorService service;
    private final DataTable table;
    private final JComboBox<Department> departmentFilter = new JComboBox<>();
    private final JTextArea schedulePreview = new JTextArea();
    private final JButton addButton = new JButton("Add Doctor");
    private final JButton editButton = new JButton("Edit");
    private final JButton deactivateButton = new JButton("Deactivate");
    private final JButton activateButton = new JButton("Activate");

    public DoctorsPanel(DoctorService service) {
        this.service = service;
        this.table = new DataTable(COLUMNS);
        buildUI();
        refresh();
    }

    private void buildUI() {
        setLayout(new BorderLayout(0, 8));
        setBorder(new EmptyBorder(12, 12, 12, 12));
        setBackground(new Color(0xF1, 0xF5, 0xF9));

        // Top toolbar
        JPanel toolbar = new JPanel(new BorderLayout(8, 0));
        toolbar.setOpaque(false);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        left.add(new JLabel("Department:"));
        left.add(departmentFilter);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        right.add(activateButton);
        right.add(deactivateButton);
        right.add(editButton);
        right.add(addButton);

        toolbar.add(left, BorderLayout.WEST);
        toolbar.add(right, BorderLayout.EAST);

        // Center: table + schedule preview
        JSplitPane centerSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT);
        centerSplit.setResizeWeight(0.7);
        centerSplit.setBorder(BorderFactory.createEmptyBorder());
        centerSplit.setDividerLocation(350);

        // Table in scroll pane
        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xE2, 0xE8, 0xF0)),
                new EmptyBorder(0, 0, 0, 0)));
        centerSplit.setTopComponent(tableScroll);

        // Schedule preview
        JPanel previewPanel = new JPanel(new BorderLayout(0, 4));
        previewPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Schedule Preview"),
                new EmptyBorder(6, 6, 6, 6)));
        schedulePreview.setEditable(false);
        schedulePreview.setFont(new Font("Monospaced", Font.PLAIN, 12));
        schedulePreview.setBackground(new Color(0xF8, 0xFA, 0xFC));
        schedulePreview.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        previewPanel.add(new JScrollPane(schedulePreview), BorderLayout.CENTER);
        centerSplit.setBottomComponent(previewPanel);

        add(toolbar, BorderLayout.NORTH);
        add(centerSplit, BorderLayout.CENTER);

        // Actions
        addButton.addActionListener(this::onAdd);
        editButton.addActionListener(this::onEdit);
        deactivateButton.addActionListener(this::onDeactivate);
        activateButton.addActionListener(this::onActivate);

        departmentFilter.addActionListener(e -> refresh());

        table.getTable().getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateButtonStates();
                updateSchedulePreview();
            }
        });

        updateButtonStates();
    }

    private void updateButtonStates() {
        boolean hasSelection = table.getSelectedModelRow() != -1;
        editButton.setEnabled(hasSelection);
        Doctor selected = getSelectedDoctor();
        if (selected != null) {
            deactivateButton.setEnabled(selected.isActive());
            activateButton.setEnabled(!selected.isActive());
        } else {
            deactivateButton.setEnabled(false);
            activateButton.setEnabled(false);
        }
    }

    private Doctor getSelectedDoctor() {
        int row = table.getSelectedModelRow();
        if (row == -1) {
            return null;
        }
        String id = (String) table.getValueAt(row, 0);
        return service.find(id).orElse(null);
    }

    private void updateSchedulePreview() {
        Doctor doctor = getSelectedDoctor();
        if (doctor == null) {
            schedulePreview.setText("");
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Doctor: ").append(doctor.getName()).append(" (").append(doctor.getId()).append(")\n");
        sb.append("Department: ").append(service.departmentName(doctor.getDepartmentId())).append("\n");
        sb.append("Specialty: ").append(doctor.getSpecialty()).append("\n");
        sb.append("Consultation Fee: ").append(doctor.getFee()).append("\n\n");
        sb.append("Working Schedule:\n");

        for (java.time.DayOfWeek day : doctor.getSchedule().getDaysOfWeek()) {
            List<LocalTime> slots = doctor.slotsOn(java.time.LocalDate.now().with(day));
            if (!slots.isEmpty()) {
                sb.append("  ").append(day).append(": ")
                        .append(slots.get(0)).append(" - ")
                        .append(slots.get(slots.size() - 1).plusMinutes(doctor.getSchedule().getSlotMinutes()))
                        .append(" (").append(slots.size()).append(" slots of ")
                        .append(doctor.getSchedule().getSlotMinutes()).append(" min)\n");
            }
        }
        if (doctor.getSchedule().getDaysOfWeek().isEmpty()) {
            sb.append("  (No working days configured)\n");
        }
        schedulePreview.setText(sb.toString());
        schedulePreview.setCaretPosition(0);
    }

    public void refresh() {
        // Update department filter
        Department selectedDept = (Department) departmentFilter.getSelectedItem();
        departmentFilter.removeAllItems();
        departmentFilter.addItem(null); // "All departments"
        for (Department dept : service.departments()) {
            departmentFilter.addItem(dept);
        }
        if (selectedDept != null) {
            for (int i = 0; i < departmentFilter.getItemCount(); i++) {
                Department item = departmentFilter.getItemAt(i);
                if (item != null && item.getId().equals(selectedDept.getId())) {
                    departmentFilter.setSelectedIndex(i);
                    break;
                }
            }
        }

        // Filter doctors
        String deptId = selectedDept != null ? selectedDept.getId() : null;
        List<Doctor> doctors = deptId != null ? service.byDepartment(deptId) : service.all();

        table.getModel().setRowCount(0);
        for (Doctor doctor : doctors) {
            String scheduleStr = doctor.getSchedule().getDaysOfWeek().stream()
                    .map(d -> d.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.ENGLISH))
                    .reduce((a, b) -> a + ", " + b)
                    .orElse("(none)");
            table.addRow(
                    doctor.getId(),
                    doctor.getName(),
                    service.departmentName(doctor.getDepartmentId()),
                    doctor.getSpecialty(),
                    doctor.getFee().toPlainString(),
                    scheduleStr,
                    doctor.isActive() ? "Active" : "Inactive");
        }
        updateButtonStates();
        updateSchedulePreview();
    }

    private void onAdd(ActionEvent event) {
        DoctorFormDialog dialog = new DoctorFormDialog(SwingUtilities.getWindowAncestor(this), service, null);
        dialog.setVisible(true);
        if (dialog.wasSaved()) {
            refresh();
            JOptionPane.showMessageDialog(this,
                    "Doctor " + dialog.saved().getId() + " added.",
                    "Success", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void onEdit(ActionEvent event) {
        Doctor doctor = getSelectedDoctor();
        if (doctor == null) {
            return;
        }
        DoctorFormDialog dialog = new DoctorFormDialog(SwingUtilities.getWindowAncestor(this), service, doctor);
        dialog.setVisible(true);
        if (dialog.wasSaved()) {
            refresh();
            JOptionPane.showMessageDialog(this,
                    "Doctor " + dialog.saved().getId() + " updated.",
                    "Success", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void onDeactivate(ActionEvent event) {
        Doctor doctor = getSelectedDoctor();
        if (doctor == null) {
            return;
        }
        int choice = JOptionPane.showConfirmDialog(this,
                "Deactivate doctor " + doctor.getId() + " (" + doctor.getName() + ")?\n" +
                        "Future appointments are kept but new bookings will be blocked.",
                "Deactivate Doctor", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        OperationResult<Doctor> result = service.deactivate(doctor.getId());
        if (result.ok()) {
            refresh();
            JOptionPane.showMessageDialog(this, result.message(), "Success", JOptionPane.INFORMATION_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(this, result.message(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void onActivate(ActionEvent event) {
        Doctor doctor = getSelectedDoctor();
        if (doctor == null) {
            return;
        }
        OperationResult<Doctor> result = service.activate(doctor.getId());
        if (result.ok()) {
            refresh();
            JOptionPane.showMessageDialog(this, result.message(), "Success", JOptionPane.INFORMATION_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(this, result.message(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}