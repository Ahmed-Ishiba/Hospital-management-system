/*
 * CareFlow - Smart Hospital Management System
 * OWNER: Member B - patients, doctors, departments and appointments
 *
 * BookingPanel.java - pick patient and doctor, date spinner, free-slot list,
 * book and cancel. On SLOT_TAKEN reload the day and highlight the slot.
 */
package careflow.ui.screens;

import careflow.core.validation.OperationResult;
import careflow.core.validation.ResultCode;
import careflow.domain.people.Department;
import careflow.domain.people.Doctor;
import careflow.domain.people.Patient;
import careflow.domain.scheduling.Appointment;
import careflow.domain.scheduling.TimeSlot;
import careflow.service.AppointmentService;
import careflow.service.DoctorService;
import careflow.service.PatientService;
import careflow.ui.components.DataTable;
import careflow.ui.components.DateInput;
import careflow.ui.dialogs.BookingDialog;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Locale;

public final class BookingPanel extends JPanel {

    private static final String[] APPOINTMENT_COLUMNS = {"ID", "Patient", "Doctor", "Date", "Time", "Status"};

    private final AppointmentService appointmentService;
    private final PatientService patientService;
    private final DoctorService doctorService;

    private final JComboBox<Patient> patientBox = new JComboBox<>();
    private final JComboBox<Doctor> doctorBox = new JComboBox<>();
    private final JComboBox<Department> departmentFilter = new JComboBox<>();
    private final JSpinner dateSpinner = DateInput.create(LocalDate.now());
    private final JList<TimeSlot> slotList = new JList<>();
    private final DefaultListModel<TimeSlot> slotModel = new DefaultListModel<>();
    private final DataTable appointmentsTable;

    private final JButton bookButton = new JButton("Book Appointment");
    private final JButton cancelButton = new JButton("Cancel Appointment");
    private final JButton refreshButton = new JButton("Refresh Slots");

    public BookingPanel(AppointmentService appointmentService,
                        PatientService patientService,
                        DoctorService doctorService) {
        this.appointmentService = appointmentService;
        this.patientService = patientService;
        this.doctorService = doctorService;
        this.appointmentsTable = new DataTable(APPOINTMENT_COLUMNS);
        buildUI();
        refresh();
    }

    private void buildUI() {
        setLayout(new BorderLayout(0, 8));
        setBorder(new EmptyBorder(12, 12, 12, 12));
        setBackground(new Color(0xF1, 0xF5, 0xF9));

        // Top toolbar with filters
        JPanel toolbar = new JPanel(new BorderLayout(8, 0));
        toolbar.setOpaque(false);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        left.add(new JLabel("Patient:"));
        left.add(patientBox);
        left.add(new JLabel("Department:"));
        left.add(departmentFilter);
        left.add(new JLabel("Doctor:"));
        left.add(doctorBox);
        left.add(new JLabel("Date:"));
        left.add(dateSpinner);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        right.add(refreshButton);
        right.add(cancelButton);
        right.add(bookButton);

        toolbar.add(left, BorderLayout.WEST);
        toolbar.add(right, BorderLayout.EAST);

        // Center: slots list + appointments table
        JSplitPane centerSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT);
        centerSplit.setResizeWeight(0.4);
        centerSplit.setBorder(BorderFactory.createEmptyBorder());
        centerSplit.setDividerLocation(280);

        // Available slots panel
        JPanel slotsPanel = new JPanel(new BorderLayout(4, 4));
        slotsPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Available Slots (double-click to book)"),
                new EmptyBorder(6, 6, 6, 6)));
        slotList.setModel(slotModel);
        slotList.setCellRenderer(new SlotCellRenderer());
        slotList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        slotList.setVisibleRowCount(6);
        slotList.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                if (evt.getClickCount() == 2 && slotList.getSelectedIndex() != -1) {
                    onBook(null);
                }
            }
        });
        slotsPanel.add(new JScrollPane(slotList), BorderLayout.CENTER);
        centerSplit.setTopComponent(slotsPanel);

        // Appointments table
        JScrollPane tableScroll = new JScrollPane(appointmentsTable);
        tableScroll.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xE2, 0xE8, 0xF0)),
                new EmptyBorder(0, 0, 0, 0)));
        centerSplit.setBottomComponent(tableScroll);

        add(toolbar, BorderLayout.NORTH);
        add(centerSplit, BorderLayout.CENTER);

        // Actions
        bookButton.addActionListener(this::onBook);
        cancelButton.addActionListener(this::onCancel);
        refreshButton.addActionListener(e -> refreshSlots());

        // Listeners for auto-refresh
        patientBox.addActionListener(e -> refreshSlots());
        doctorBox.addActionListener(e -> refreshSlots());
        departmentFilter.addActionListener(e -> refreshDoctors());
        dateSpinner.addChangeListener(e -> refreshSlots());

        // Enable/disable buttons based on selection
        slotList.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateButtonStates();
            }
        });
        appointmentsTable.getTable().getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateButtonStates();
            }
        });

        buildDepartmentFilter();
        refreshPatients();
        refreshDoctors();
        refreshSlots();
        refreshAppointments();
        updateButtonStates();
    }

    private void buildDepartmentFilter() {
        departmentFilter.addItem(null); // "All departments"
        for (Department dept : doctorService.departments()) {
            departmentFilter.addItem(dept);
        }
    }

    private void refreshPatients() {
        Patient selected = (Patient) patientBox.getSelectedItem();
        patientBox.removeAllItems();
        for (Patient patient : patientService.search("")) {
            if (patient.isActive()) {
                patientBox.addItem(patient);
            }
        }
        if (selected != null) {
            for (int i = 0; i < patientBox.getItemCount(); i++) {
                if (patientBox.getItemAt(i).getId().equals(selected.getId())) {
                    patientBox.setSelectedIndex(i);
                    break;
                }
            }
        }
    }

    private void refreshDoctors() {
        Doctor selected = (Doctor) doctorBox.getSelectedItem();
        doctorBox.removeAllItems();
        Department dept = (Department) departmentFilter.getSelectedItem();
        String deptId = dept != null ? dept.getId() : null;
        for (Doctor doctor : doctorService.byDepartment(deptId)) {
            if (doctor.isActive()) {
                doctorBox.addItem(doctor);
            }
        }
        if (selected != null) {
            for (int i = 0; i < doctorBox.getItemCount(); i++) {
                if (doctorBox.getItemAt(i).getId().equals(selected.getId())) {
                    doctorBox.setSelectedIndex(i);
                    break;
                }
            }
        }
        refreshSlots();
    }

    private void refreshSlots() {
        slotModel.clear();
        Doctor doctor = (Doctor) doctorBox.getSelectedItem();
        LocalDate date = DateInput.get(dateSpinner);
        if (doctor != null && date != null) {
            List<TimeSlot> slots = appointmentService.freeSlots(doctor.getId(), date);
            for (TimeSlot slot : slots) {
                slotModel.addElement(slot);
            }
        }
        if (!slotModel.isEmpty()) {
            slotList.setSelectedIndex(0);
        }
        updateButtonStates();
    }

    private void refreshAppointments() {
        LocalDate date = DateInput.get(dateSpinner);
        if (date == null) {
            return;
        }
        List<Appointment> appointments = appointmentService.appointmentsOn(date);
        appointmentsTable.getModel().setRowCount(0);
        for (Appointment appointment : appointments) {
            Patient patient = patientService.find(appointment.getPatientId()).orElse(null);
            Doctor doctor = doctorService.find(appointment.getDoctorId()).orElse(null);
            appointmentsTable.addRow(
                    appointment.getId(),
                    patient != null ? patient.getName() + " (" + patient.getId() + ")" : appointment.getPatientId(),
                    doctor != null ? doctor.getName() + " (" + doctor.getId() + ")" : appointment.getDoctorId(),
                    appointment.getSlot().getDate().toString(),
                    appointment.getSlot().getStart().toString(),
                    appointment.getStatus()
            );
        }
        updateButtonStates();
    }

    public void refresh() {
        refreshPatients();
        refreshDoctors();
        refreshSlots();
        refreshAppointments();
    }

    private void updateButtonStates() {
        boolean hasSlotSelection = slotList.getSelectedIndex() != -1;
        boolean hasAppointmentSelection = appointmentsTable.getSelectedModelRow() != -1;

        Doctor doctor = (Doctor) doctorBox.getSelectedItem();
        Patient patient = (Patient) patientBox.getSelectedItem();
        LocalDate date = DateInput.get(dateSpinner);

        bookButton.setEnabled(hasSlotSelection && doctor != null && patient != null && date != null);

        if (hasAppointmentSelection) {
            Appointment selected = getSelectedAppointment();
            cancelButton.setEnabled(selected != null && selected.getStatus().equals("BOOKED"));
        } else {
            cancelButton.setEnabled(false);
        }
    }

    private Appointment getSelectedAppointment() {
        int row = appointmentsTable.getSelectedModelRow();
        if (row == -1) {
            return null;
        }
        String id = (String) appointmentsTable.getValueAt(row, 0);
        return appointmentService.find(id).orElse(null);
    }

    private void onBook(ActionEvent event) {
        Doctor doctor = (Doctor) doctorBox.getSelectedItem();
        Patient patient = (Patient) patientBox.getSelectedItem();
        LocalDate date = DateInput.get(dateSpinner);
        TimeSlot slot = slotList.getSelectedValue();

        if (doctor == null || patient == null || date == null || slot == null) {
            return;
        }

        OperationResult<Appointment> result =
                appointmentService.book(patient.getId(), doctor.getId(), date, slot.getStart());

        if (result.ok()) {
            refreshSlots();
            refreshAppointments();
            JOptionPane.showMessageDialog(this,
                    "Appointment " + result.value().getId() + " booked for "
                            + patient.getName() + " with " + doctor.getName()
                            + " on " + date + " at " + slot.getStart(),
                    "Success", JOptionPane.INFORMATION_MESSAGE);
        } else {
            if (result.code() == ResultCode.SLOT_TAKEN) {
                refreshSlots(); // Reload to show current state
            }
            JOptionPane.showMessageDialog(this, result.message(),
                    "Booking Failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void onCancel(ActionEvent event) {
        Appointment appointment = getSelectedAppointment();
        if (appointment == null) {
            return;
        }
        if (!appointment.getStatus().equals("BOOKED")) {
            JOptionPane.showMessageDialog(this,
                    "Only BOOKED appointments can be cancelled.",
                    "Cannot Cancel", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int choice = JOptionPane.showConfirmDialog(this,
                "Cancel appointment " + appointment.getId() + "?\n" +
                        "Patient: " + appointment.getPatientId() +
                        ", Doctor: " + appointment.getDoctorId() +
                        ", " + appointment.getSlot().getDate() + " " + appointment.getSlot().getStart(),
                "Cancel Appointment", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        OperationResult<Appointment> result = appointmentService.cancel(appointment.getId());
        if (result.ok()) {
            refreshSlots();
            refreshAppointments();
            JOptionPane.showMessageDialog(this, result.message(),
                    "Success", JOptionPane.INFORMATION_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(this, result.message(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static class SlotCellRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value,
                                                      int index, boolean isSelected, boolean cellHasFocus) {
            super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            if (value instanceof TimeSlot slot) {
                setText(slot.getStart().toString() + "  (Dr. " + slot.getDoctorId() + ")");
            }
            return this;
        }
    }
}