/*
GUI for the login frame
design decisions:
- pass the auth service as parameter to constructor, bec. gui should not be responsible 
for creating authentication logic
- password is stored as char[] because professor hossam said so lmao
- seperation of responsibility into Repository, password hasher and session
*/


package com.careflow.ui.shell;

import com.careflow.security.AuthService;
import com.careflow.security.User;
import com.careflow.core.validation.OperationResult;

import javax.swing.*;
import javax.swing.border.EmptyBorder;

import java.awt.*;
import java.util.Arrays;

public class LoginFrame extends JFrame {

    private final AuthService authService;

    private JTextField usernameField;
    private JPasswordField passwordField;
    private JButton loginButton;
    private JLabel errorLabel;

    public LoginFrame(AuthService authService) {

        this.authService = authService;

        initializeFrame();
        initializeComponents();
        layoutComponents();
        attachListeners();
    }

    private void initializeFrame() {

        setTitle("CareFlow - Login");

        setSize(450, 520);

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        setLocationRelativeTo(null);

        setResizable(false);
    }

    private void initializeComponents() {

        usernameField = new JTextField(20);

        passwordField = new JPasswordField(20);

        loginButton = new JButton("Login");

        errorLabel = new JLabel(" ");

        errorLabel.setForeground(Color.RED);

        errorLabel.setHorizontalAlignment(
                SwingConstants.CENTER
        );

        loginButton.setFocusPainted(false);

        loginButton.setCursor(
                new Cursor(Cursor.HAND_CURSOR)
        );
    }

    private void layoutComponents() {

        JPanel mainPanel = new JPanel();

        mainPanel.setLayout(
                new BoxLayout(mainPanel, BoxLayout.Y_AXIS)
        );

        mainPanel.setBorder(
                new EmptyBorder(45, 50, 45, 50)
        );

        mainPanel.setBackground(Color.WHITE);

        JLabel titleLabel = new JLabel("CareFlow");

        titleLabel.setFont(
                new Font("SansSerif", Font.BOLD, 32)
        );

        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subtitleLabel = new JLabel(
                "Smart Hospital Management System"
        );

        subtitleLabel.setFont(
                new Font("SansSerif", Font.PLAIN, 13)
        );

        subtitleLabel.setForeground(Color.GRAY);

        subtitleLabel.setAlignmentX(
                Component.CENTER_ALIGNMENT
        );

        JLabel usernameLabel = new JLabel("Username");

        usernameLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        usernameField.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, 38)
        );

        JLabel passwordLabel = new JLabel("Password");

        passwordLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        passwordField.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, 38)
        );

        loginButton.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, 42)
        );

        loginButton.setAlignmentX(
                Component.CENTER_ALIGNMENT
        );

        errorLabel.setAlignmentX(
                Component.CENTER_ALIGNMENT
        );

        mainPanel.add(titleLabel);
        mainPanel.add(Box.createVerticalStrut(8));

        mainPanel.add(subtitleLabel);
        mainPanel.add(Box.createVerticalStrut(45));

        mainPanel.add(usernameLabel);
        mainPanel.add(Box.createVerticalStrut(8));

        mainPanel.add(usernameField);
        mainPanel.add(Box.createVerticalStrut(20));

        mainPanel.add(passwordLabel);
        mainPanel.add(Box.createVerticalStrut(8));

        mainPanel.add(passwordField);
        mainPanel.add(Box.createVerticalStrut(30));

        mainPanel.add(loginButton);
        mainPanel.add(Box.createVerticalStrut(15));

        mainPanel.add(errorLabel);

        setContentPane(mainPanel);
    }

    private void attachListeners() {

        loginButton.addActionListener(
                event -> authenticate()
        );

        passwordField.addActionListener(
                event -> authenticate()
        );
    }

    private void authenticate() {

        String username = usernameField.getText().trim();

        char[] password = passwordField.getPassword();

        loginButton.setEnabled(false);

        errorLabel.setText(" ");

        try {

            OperationResult<User> result =
                    authService.login(username, password);

            if (result.isSuccessful()) {

                User user = result.getData();

                JOptionPane.showMessageDialog(
                        this,
                        "Welcome, " + user.getFullName() + "!",
                        "Login Successful",
                        JOptionPane.INFORMATION_MESSAGE
                );

                openMainApplication();

            } else {

                errorLabel.setText(result.getMessage());

                passwordField.setText("");

            }

        } catch (RuntimeException exception) {

            errorLabel.setText(
                    "Unable to log in. Please try again."
            );

        } finally {

            Arrays.fill(password, '\0');

            loginButton.setEnabled(true);

        }
    }

    private void openMainApplication() {

        /*
         *TODO: when implementing the application shell.
         */

        dispose();
    }

}