/*
 * CareFlow - Smart Hospital Management System
 * OWNER: Member B - patients, doctors, departments and appointments
 *
 * PatientFormDialog.java - modal form used to register a new patient or edit an existing one.
 * The dialog only checks the SHAPE of each field (not empty, phone looks like a phone, date parses);
 * the business rules (duplicate patient, future birth date) stay in PatientService. Every refusal
 * from the service is shown next to the field it belongs to and the dialog stays open.
 */
package careflow.ui.dialogs;

import careflow.core.validation.OperationResult;
import careflow.domain.people.Patient;
import careflow.service.PatientService;
import careflow.ui.components.DateInput;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.regex.Pattern;

public final class PatientFormDialog extends JDialog {

    private static final Pattern PHONE = Pattern.compile("\\+?[0-9 \\-]{7,16}");
    private static final Color ERROR_COLOR = new Color(0xB0, 0x1C, 0x1C);

    private final PatientService service;
    private final Patient editing;

    private final JTextField nameField = new JTextField(24);
    private final JTextField phoneField = new JTextField(24);
    private final JTextField birthField = new JTextField(24);
    private final JTextField addressField = new JTextField(24);
    private final JTextField emergencyField = new JTextField(24);

    private final JLabel nameError = errorLabel();
    private final JLabel phoneError = errorLabel();
    private final JLabel birthError = errorLabel();
    private final JLabel formError = errorLabel();

    private Patient saved;

    /** Pass null for {@code editing} to register a new patient. */
    public PatientFormDialog(Window owner, PatientService service, Patient editing) {
        super(owner, editing == null ? "Register patient" : "Edit patient " + editing.getId(),
                ModalityType.APPLICATION_MODAL);
        this.service = service;
        this.editing = editing;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);

        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setBorder(new EmptyBorder(16, 16, 12, 16));
        content.add(buildForm(), BorderLayout.CENTER);
        content.add(buildButtons(), BorderLayout.SOUTH);
        setContentPane(content);

        if (editing != null) {
            nameField.setText(editing.getName());
            phoneField.setText(editing.getPhone());
            birthField.setText(editing.getBirthDate().toString());
            birthField.setEnabled(false); // the birth date is part of the patient's identity
            addressField.setText(editing.getAddress());
            emergencyField.setText(editing.getEmergencyContact());
        }

        pack();
        setLocationRelativeTo(owner);
        SwingUtilities.invokeLater(nameField::requestFocusInWindow);
    }

    public boolean wasSaved() {
        return saved != null;
    }

    public Patient saved() {
        return saved;
    }

    private JPanel buildForm() {
        JPanel form = new JPanel(new GridBagLayout());
        int row = 0;
        row = addRow(form, row, "Full name *", nameField, nameError);
        row = addRow(form, row, "Phone *", phoneField, phoneError);
        birthField.setToolTipText("Format: yyyy-MM-dd, for example 1995-04-23");
        row = addRow(form, row, "Birth date * (yyyy-MM-dd)", birthField, birthError);
        row = addRow(form, row, "Address", addressField, null);
        row = addRow(form, row, "Emergency contact", emergencyField, null);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.WEST;
        form.add(formError, gbc);
        return form;
    }

    private static int addRow(JPanel form, int row, String label, JComponent field, JLabel error) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(3, 3, 0, 8);
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0;
        gbc.gridy = row;
        form.add(new JLabel(label), gbc);

        gbc.gridx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;
        form.add(field, gbc);

        gbc.gridy = row + 1;
        gbc.insets = new Insets(0, 3, 2, 8);
        form.add(error == null ? new JLabel(" ") : error, gbc);
        return row + 2;
    }

    private JPanel buildButtons() {
        JButton saveButton = new JButton(editing == null ? "Register" : "Save changes");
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
        return buttons;
    }

    private void submit() {
        nameError.setText(" ");
        phoneError.setText(" ");
        birthError.setText(" ");
        formError.setText(" ");

        String name = nameField.getText().trim();
        String phone = phoneField.getText().trim();
        LocalDate birthDate = null;
        boolean valid = true;

        if (name.length() < 2) {
            nameError.setText("Enter the patient's full name.");
            valid = false;
        }
        if (!PHONE.matcher(phone).matches()) {
            phoneError.setText("Enter a phone number such as +201001234567.");
            valid = false;
        }
        if (editing == null) {
            try {
                birthDate = LocalDate.parse(birthField.getText().trim());
            } catch (DateTimeParseException invalid) {
                birthError.setText("Use the format yyyy-MM-dd.");
                valid = false;
            }
        }
        if (!valid) {
            return;
        }

        OperationResult<Patient> result = editing == null
                ? service.register(name, phone, birthDate,
                        addressField.getText(), emergencyField.getText())
                : service.update(editing.getId(), name, phone,
                        addressField.getText(), emergencyField.getText());

        if (result.ok()) {
            saved = result.value();
            dispose();
            return;
        }

        // Show the service's refusal next to the field that caused it.
        switch (result.code()) {
            case DUPLICATE_PATIENT -> phoneError.setText(result.message());
            default -> formError.setText(result.message());
        }
        pack();
    }

    private static JLabel errorLabel() {
        JLabel label = new JLabel(" ");
        label.setForeground(ERROR_COLOR);
        label.setFont(label.getFont().deriveFont(11f));
        return label;
    }
}
