/*
 * CareFlow - Smart Hospital Management System
 * OWNER: Member B - patients, doctors, departments and appointments
 *
 * DoctorFormDialog.java - modal form used to add a doctor or edit an existing one.
 * Collects name, department, specialty, consultation fee and the weekly working schedule
 * (working days, start, end and slot length). The dialog only parses the input; DoctorService
 * and WorkingSchedule decide whether the values are acceptable and the dialog shows their message.
 */
package careflow.ui.dialogs;

import careflow.core.validation.OperationResult;
import careflow.domain.people.Department;
import careflow.domain.people.Doctor;
import careflow.domain.people.WorkingSchedule;
import careflow.service.DoctorService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.time.format.TextStyle;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class DoctorFormDialog extends JDialog {

    private static final Color ERROR_COLOR = new Color(0xB0, 0x1C, 0x1C);

    // Sunday first, because the working week in Egypt starts on Sunday.
    private static final DayOfWeek[] WEEK = {
            DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY
    };

    private final DoctorService service;
    private final Doctor editing;

    private final JTextField nameField = new JTextField(22);
    private final JComboBox<Department> departmentBox = new JComboBox<>();
    private final JTextField specialtyField = new JTextField(22);
    private final JTextField feeField = new JTextField("200.00", 22);
    private final JTextField startField = new JTextField("09:00", 8);
    private final JTextField endField = new JTextField("17:00", 8);
    private final JSpinner slotSpinner = new JSpinner(new SpinnerNumberModel(30, 5, 240, 5));
    private final JCheckBox[] dayBoxes = new JCheckBox[WEEK.length];
    private final JLabel errorLabel = new JLabel(" ");

    private Doctor saved;

    /** Pass null for {@code editing} to add a new doctor. */
    public DoctorFormDialog(Window owner, DoctorService service, Doctor editing) {
        super(owner, editing == null ? "Add doctor" : "Edit doctor " + editing.getId(),
                ModalityType.APPLICATION_MODAL);
        this.service = service;
        this.editing = editing;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);

        for (Department department : service.departments()) {
            departmentBox.addItem(department);
        }

        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setBorder(new EmptyBorder(16, 16, 12, 16));
        content.add(buildForm(), BorderLayout.CENTER);
        content.add(buildSouth(), BorderLayout.SOUTH);
        setContentPane(content);

        if (editing != null) {
            fillFrom(editing);
        } else {
            for (int i = 0; i < WEEK.length; i++) {
                // default: Sunday to Thursday
                dayBoxes[i].setSelected(WEEK[i] != DayOfWeek.FRIDAY && WEEK[i] != DayOfWeek.SATURDAY);
            }
        }

        pack();
        setLocationRelativeTo(owner);
        SwingUtilities.invokeLater(nameField::requestFocusInWindow);
    }

    public boolean wasSaved() {
        return saved != null;
    }

    public Doctor saved() {
        return saved;
    }

    private JPanel buildForm() {
        JPanel form = new JPanel(new GridBagLayout());
        int row = 0;
        row = addRow(form, row, "Full name *", nameField);
        row = addRow(form, row, "Department *", departmentBox);
        row = addRow(form, row, "Specialty *", specialtyField);
        row = addRow(form, row, "Consultation fee *", feeField);

        JPanel days = new JPanel(new GridLayout(2, 4, 4, 2));
        for (int i = 0; i < WEEK.length; i++) {
            dayBoxes[i] = new JCheckBox(WEEK[i].getDisplayName(TextStyle.SHORT, Locale.ENGLISH));
            days.add(dayBoxes[i]);
        }
        row = addRow(form, row, "Working days *", days);

        JPanel hours = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        hours.add(new JLabel("from"));
        hours.add(startField);
        hours.add(new JLabel("to"));
        hours.add(endField);
        hours.add(new JLabel("slot (min)"));
        hours.add(slotSpinner);
        row = addRow(form, row, "Hours * (HH:mm)", hours);
        return form;
    }

    private static int addRow(JPanel form, int row, String label, JComponent field) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 3, 4, 8);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.gridy = row;

        gbc.gridx = 0;
        form.add(new JLabel(label), gbc);

        gbc.gridx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;
        form.add(field, gbc);
        return row + 1;
    }

    private JPanel buildSouth() {
        errorLabel.setForeground(ERROR_COLOR);

        JButton saveButton = new JButton(editing == null ? "Add doctor" : "Save changes");
        JButton cancelButton = new JButton("Cancel");
        saveButton.addActionListener(event -> submit());
        cancelButton.addActionListener(event -> dispose());

        getRootPane().setDefaultButton(saveButton);
        getRootPane().registerKeyboardAction(
                event -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.add(cancelButton);
        buttons.add(saveButton);

        JPanel south = new JPanel(new BorderLayout(0, 8));
        south.add(errorLabel, BorderLayout.NORTH);
        south.add(buttons, BorderLayout.SOUTH);
        return south;
    }

    private void fillFrom(Doctor doctor) {
        nameField.setText(doctor.getName());
        specialtyField.setText(doctor.getSpecialty());
        feeField.setText(doctor.getFee().toPlainString());

        for (int i = 0; i < departmentBox.getItemCount(); i++) {
            if (departmentBox.getItemAt(i).getId().equals(doctor.getDepartmentId())) {
                departmentBox.setSelectedIndex(i);
            }
        }

        WorkingSchedule schedule = doctor.getSchedule();
        for (int i = 0; i < WEEK.length; i++) {
            dayBoxes[i].setSelected(schedule.getDaysOfWeek().contains(WEEK[i]));
        }
        startField.setText(schedule.getStartTime().toString());
        endField.setText(schedule.getEndTime().toString());
        slotSpinner.setValue(schedule.getSlotMinutes());
    }

    private void submit() {
        errorLabel.setText(" ");

        Department department = (Department) departmentBox.getSelectedItem();
        if (department == null) {
            errorLabel.setText("Create a department first.");
            return;
        }

        BigDecimal fee;
        try {
            fee = new BigDecimal(feeField.getText().trim());
        } catch (NumberFormatException invalid) {
            errorLabel.setText("Enter the fee as a number, for example 250.00.");
            return;
        }

        Set<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
        for (int i = 0; i < WEEK.length; i++) {
            if (dayBoxes[i].isSelected()) {
                days.add(WEEK[i]);
            }
        }
        if (days.isEmpty()) {
            errorLabel.setText("Choose at least one working day.");
            return;
        }

        WorkingSchedule schedule;
        try {
            schedule = new WorkingSchedule(
                    days,
                    LocalTime.parse(startField.getText().trim()),
                    ((Number) slotSpinner.getValue()).intValue(),
                    LocalTime.parse(endField.getText().trim()));
        } catch (DateTimeParseException invalid) {
            errorLabel.setText("Use HH:mm for the start and end time, for example 09:00.");
            return;
        } catch (IllegalArgumentException invalidSchedule) {
            errorLabel.setText(invalidSchedule.getMessage());
            return;
        }

        OperationResult<Doctor> result = editing == null
                ? service.addDoctor(nameField.getText(), department.getId(),
                        specialtyField.getText(), fee, schedule)
                : service.updateDoctor(editing.getId(), nameField.getText(), department.getId(),
                        specialtyField.getText(), fee, schedule);

        if (!result.ok()) {
            errorLabel.setText(result.message());
            return;
        }
        saved = result.value();
        dispose();
    }
}
