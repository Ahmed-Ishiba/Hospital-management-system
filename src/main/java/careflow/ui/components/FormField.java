package careflow.ui.components;

// Combines a form label and input field into one reusable component.

import careflow.ui.theme.Theme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class FormField extends JPanel {

    private final JTextField input;

    public FormField(String labelText) {
        this(labelText, false);
    }

    public FormField(String labelText, boolean password) {
        setLayout(new BorderLayout(0, 6));
        setOpaque(false);

        JLabel label = new JLabel(labelText);
        label.setFont(Theme.BODY_FONT);
        label.setForeground(Theme.TEXT);

        input = password
                ? new JPasswordField()
                : new JTextField();

        input.setFont(Theme.BODY_FONT);
        input.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                new EmptyBorder(7, 9, 7, 9)
        ));

        add(label, BorderLayout.NORTH);
        add(input, BorderLayout.CENTER);
    }

    public String getText() {
        if (input instanceof JPasswordField passwordField) {
            return new String(passwordField.getPassword());
        }

        return input.getText();
    }

    public char[] getPassword() {
        if (input instanceof JPasswordField passwordField) {
            return passwordField.getPassword();
        }

        return input.getText().toCharArray();
    }

    public void setText(String text) {
        input.setText(text);
    }

    public void clear() {
        input.setText("");
    }

    public JTextField getInput() {
        return input;
    }
}