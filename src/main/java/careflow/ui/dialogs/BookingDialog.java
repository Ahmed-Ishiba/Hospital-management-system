/*
 * CareFlow - Smart Hospital Management System
 * OWNER: Member B - patients, doctors, departments and appointments
 *
 * BookingDialog.java - modal form used to book a new appointment.
 * Patient/doctor/date inputs, slot picker, confirmation panel.
 * Calls AppointmentService.book and reports the OperationResult.
 */
package careflow.ui.dialogs;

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
import careflow.ui.components.DateInput;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;

public final class BookingDialog extends JDialog {

    private static final Color ERROR_COLOR = new Color(0xB0, 0x1C, 0x1C);

    private final AppointmentService appointmentService;
    private final PatientService patientService;
    private final DoctorService doctorService;

    private final JComboBox<Patient> patientBox = new JComboBox<>();
    private final JComboBox<Doctor> doctorBox = new JComboBox<>();
    private final JComboBox<Department> departmentFilter = new JComboBox<>();
    private final JSpinner dateSpinner = DateInput.create(LocalDate.now());
    private final JList<TimeSlot> slotList = new JList<>();
    private final DefaultListModel<TimeSlot> slotModel = new DefaultListModel<>();
    private final JLabel patientError = errorLabel();
    private final JLabel doctorError = errorLabel();
    private final JLabel dateError = errorLabel();
    private final JLabel slotError = errorLabel();
    private final JLabel formError = errorLabel();

    private Appointment booked;

    public BookingDialog(Window owner, AppointmentService appointmentService,
                         PatientService patientService, DoctorService doctorService) {
        super(owner, "Book Appointment", ModalityType.APPLICATION_MODAL);
        this.appointmentService = appointmentService;
        this.patientService = patientService;
        this.doctorService = doctorService;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);

        buildDoctorFilter();
        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setBorder(new EmptyBorder(16, 16, 12, 16));
        content.add(buildForm(), BorderLayout.CENTER);
        content.add(buildButtons(), BorderLayout.SOUTH);
        setContentPane(content);

        refreshPatients();
        refreshDoctors();
        refreshSlots();

        pack();
        setLocationRelativeTo(owner);
        SwingUtilities.invokeLater(patientBox::requestFocusInWindow);
    }

    public boolean wasBooked() {
        return booked != null;
    }

    public Appointment booked() {
        return booked;
    }

    private void buildDoctorFilter() {
        departmentFilter.addItem(null); // "All departments"
        for (Department dept : doctorService.departments()) {
            departmentFilter.addItem(dept);
        }
        departmentFilter.addActionListener(e -> refreshDoctors());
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
    }

    private JPanel buildForm() {
        JPanel form = new JPanel(new GridBagLayout());
        int row = 0;
        row = addRow(form, row, "Patient *", patientBox, patientError);
        row = addRow(form, row, "Department", departmentFilter, null);
        row = addRow(form, row, "Doctor *", doctorBox, doctorError);
        row = addRow(form, row, "Date *", dateSpinner, dateError);

        JPanel slotPanel = new JPanel(new BorderLayout(4, 4));
        slotPanel.add(new JLabel("Available slots (double-click to book):"), BorderLayout.NORTH);
        slotList.setModel(slotModel);
        slotList.setCellRenderer(new SlotCellRenderer());
        slotList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        slotList.setVisibleRowCount(6);
        slotList.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                if (evt.getClickCount() == 2 && slotList.getSelectedIndex() != -1) {
                    submit(null);
                }
            }
        });
        JScrollPane slotScroll = new JScrollPane(slotList);
        slotScroll.setPreferredSize(new Dimension(300, 150));
        slotPanel.add(slotScroll, BorderLayout.CENTER);
        slotPanel.add(slotError, BorderLayout.SOUTH);
        row = addRow(form, row, "Slots *", slotPanel, null);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(8, 0, 0, 0);
        form.add(formError, gbc);
        return form;
    }

    private static int addRow(JPanel form, int row, String label, JComponent field, JLabel error) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 3, 0, 8);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.gridy = row;

        gbc.gridx = 0;
        form.add(new JLabel(label), gbc);

        gbc.gridx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;
        form.add(field, gbc);

        if (error != null) {
            gbc.gridy = row + 1;
            gbc.insets = new Insets(0, 3, 4, 8);
            gbc.fill = GridBagConstraints.NONE;
            gbc.weightx = 0;
            form.add(error, gbc);
        }
        return row + (error != null ? 2 : 1);
    }

    private JPanel buildButtons() {
        JButton bookButton = new JButton("Book Appointment");
        JButton cancelButton = new JButton("Cancel");
        bookButton.addActionListener(this::submit);
        cancelButton.addActionListener(event -> dispose());

        getRootPane().setDefaultButton(bookButton);
        getRootPane().registerKeyboardAction(
                event -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.add(cancelButton);
        buttons.add(bookButton);
        return buttons;
    }

    private void submit(ActionEvent event) {
        patientError.setText(" ");
        doctorError.setText(" ");
        dateError.setText(" ");
        slotError.setText(" ");
        formError.setText(" ");

        Patient patient = (Patient) patientBox.getSelectedItem();
        Doctor doctor = (Doctor) doctorBox.getSelectedItem();
        LocalDate date = DateInput.get(dateSpinner);
        TimeSlot slot = slotList.getSelectedValue();

        boolean valid = true;

        if (patient == null) {
            patientError.setText("Select a patient.");
            valid = false;
        }
        if (doctor == null) {
            doctorError.setText("Select a doctor.");
            valid = false;
        }
        if (date == null) {
            dateError.setText("Select a date.");
            valid = false;
        }
        if (slot == null) {
            slotError.setText("Select an available slot.");
            valid = false;
        }
        if (!valid) {
            return;
        }

        OperationResult<Appointment> result =
                appointmentService.book(patient.getId(), doctor.getId(), date, slot.getStart());

        if (result.ok()) {
            booked = result.value();
            dispose();
            return;
        }

        // Show error from service
        switch (result.code()) {
            case SLOT_TAKEN -> {
                slotError.setText(result.message());
                refreshSlots(); // Reload to show current state
            }
            case NOT_FOUND -> {
                if (result.message().contains("Patient")) {
                    patientError.setText(result.message());
                } else if (result.message().contains("Doctor")) {
                    doctorError.setText(result.message());
                } else {
                    formError.setText(result.message());
                }
            }
            case INVALID_TRANSITION, VALIDATION_ERROR -> formError.setText(result.message());
            default -> formError.setText(result.message());
        }
        pack();
    }

    private void submit() {
        submit(null);
    }

    private static JLabel errorLabel() {
        JLabel label = new JLabel(" ");
        label.setForeground(ERROR_COLOR);
        label.setFont(label.getFont().deriveFont(11f));
        return label;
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