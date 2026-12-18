package careflow.ui.screens;

import careflow.persistence.Repository;
import careflow.platform.ActivityEntry;
import careflow.platform.ActivityLog;
import careflow.platform.SystemConfiguration;
import careflow.security.AuthorizationService;
import careflow.security.PasswordHasher;
import careflow.security.Permission;
import careflow.security.Role;
import careflow.security.User;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public final class AdministrationPanel extends JPanel {

    private final Repository<User, String> userRepository;
    private final PasswordHasher passwordHasher;
    private final AuthorizationService authorizationService;
    private final ActivityLog activityLog;
    private final SystemConfiguration configuration;

    private final DefaultTableModel userTableModel =
            new DefaultTableModel(
                    new Object[]{"ID", "Username", "Full Name", "Role", "Active"},
                    0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };

    private final JTable userTable = new JTable(userTableModel);

    private final JComboBox<Role> roleSelector =
            new JComboBox<>(Role.values());

    private final JPanel permissionList =
            new JPanel(new GridLayout(0, 2, 8, 5));

    private final JCheckBox[] permissionBoxes =
            new JCheckBox[Permission.values().length];

    private final JTextField hospitalNameField =
            new JTextField(20);

    private final JSpinner discountLimitSpinner =
            new JSpinner(new SpinnerNumberModel(20.0, 0.0, 100.0, 1.0));

    private final JSpinner priorityWeightSpinner =
            new JSpinner(new SpinnerNumberModel(1, 0, 100, 1));

    private final JSpinner waitingWeightSpinner =
            new JSpinner(new SpinnerNumberModel(1, 0, 100, 1));

    private final JSpinner noResponseSpinner =
            new JSpinner(new SpinnerNumberModel(3, 1, 100, 1));

    private final DefaultTableModel activityTableModel =
            new DefaultTableModel(
                    new Object[]{"Timestamp", "Actor", "Action", "Details"},
                    0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };

    public AdministrationPanel(
            Repository<User, String> userRepository,
            PasswordHasher passwordHasher,
            AuthorizationService authorizationService,
            ActivityLog activityLog,
            SystemConfiguration configuration) {

        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
        this.authorizationService = authorizationService;
        this.activityLog = activityLog;
        this.configuration = configuration;

        if (userRepository == null
                || passwordHasher == null
                || authorizationService == null
                || activityLog == null
                || configuration == null) {
            throw new IllegalArgumentException(
                    "Administration dependencies cannot be null.");
        }

        setLayout(new BorderLayout());

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Users", createUsersTab());
        tabs.addTab("Role Permissions", createPermissionsTab());
        tabs.addTab("Configuration", createConfigurationTab());
        tabs.addTab("Activity Log", createActivityTab());

        add(tabs, BorderLayout.CENTER);

        refreshUsers();
        refreshActivity();
        loadConfiguration();
        loadPermissionsForSelectedRole();
    }

    // -----------------------------------------------------------------
    // Users
    // -----------------------------------------------------------------

    private JPanel createUsersTab() {

        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        userTable.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);

        panel.add(new JScrollPane(userTable), BorderLayout.CENTER);

        JButton addButton = new JButton("Create User");
        addButton.addActionListener(event -> createUser());

        JButton roleButton = new JButton("Change Role");
        roleButton.addActionListener(event -> changeSelectedRole());

        JButton deactivateButton = new JButton("Deactivate");
        deactivateButton.addActionListener(
                event -> setSelectedUserActive(false));

        JButton activateButton = new JButton("Reactivate");
        activateButton.addActionListener(
                event -> setSelectedUserActive(true));

        JButton refreshButton = new JButton("Refresh");
        refreshButton.addActionListener(
                event -> refreshUsers());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(addButton);
        buttons.add(roleButton);
        buttons.add(deactivateButton);
        buttons.add(activateButton);
        buttons.add(refreshButton);

        panel.add(buttons, BorderLayout.SOUTH);

        return panel;
    }

    private void refreshUsers() {

        userTableModel.setRowCount(0);

        for (User user : userRepository.findAll()) {
            userTableModel.addRow(new Object[]{
                    user.getId(),
                    user.getUsername(),
                    user.getFullName(),
                    user.getRole(),
                    user.isActive()
            });
        }
    }

    private void createUser() {

        JTextField idField = new JTextField();
        JTextField usernameField = new JTextField();
        JTextField fullNameField = new JTextField();
        JPasswordField passwordField = new JPasswordField();
        JComboBox<Role> roleField =
                new JComboBox<>(Role.values());

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));

        form.add(new JLabel("User ID:"));
        form.add(idField);

        form.add(new JLabel("Username:"));
        form.add(usernameField);

        form.add(new JLabel("Full name:"));
        form.add(fullNameField);

        form.add(new JLabel("Password:"));
        form.add(passwordField);

        form.add(new JLabel("Role:"));
        form.add(roleField);

        int choice = JOptionPane.showConfirmDialog(
                this,
                form,
                "Create User",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);

        if (choice != JOptionPane.OK_OPTION) {
            passwordField.setText("");
            return;
        }

        String id = idField.getText().trim();
        String username = usernameField.getText().trim();
        String fullName = fullNameField.getText().trim();
        char[] password = passwordField.getPassword();

        try {

            if (id.isEmpty() || username.isEmpty()
                    || fullName.isEmpty() || password.length == 0) {
                throw new IllegalArgumentException(
                        "All fields are required.");
            }

            if (userRepository.findById(id).isPresent()) {
                throw new IllegalArgumentException(
                        "That user ID already exists.");
            }

            if (userRepository.findBy(
                    user -> user.getUsername()
                            .equalsIgnoreCase(username)).isPresent()) {
                throw new IllegalArgumentException(
                        "That username is already in use.");
            }

            PasswordHasher.PasswordData passwordData =
                    passwordHasher.hashPassword(password);

            User user = new User(
                    id,
                    username,
                    fullName,
                    (Role) roleField.getSelectedItem(),
                    passwordData.salt(),
                    passwordData.hash(),
                    true);

            userRepository.save(user);

            activityLog.record(
                    "Administrator",
                    "User created",
                    "Created account for " + username);

            refreshUsers();

            showMessage("User created successfully.");

        } catch (RuntimeException exception) {
            showError(exception.getMessage());
        } finally {
            java.util.Arrays.fill(password, '\0');
            passwordField.setText("");
        }
    }

    private void changeSelectedRole() {

        User selected = getSelectedUser();

        if (selected == null) {
            showError("Select a user first.");
            return;
        }

        JComboBox<Role> roleField =
                new JComboBox<>(Role.values());

        roleField.setSelectedItem(selected.getRole());

        int choice = JOptionPane.showConfirmDialog(
                this,
                roleField,
                "Change Role for " + selected.getUsername(),
                JOptionPane.OK_CANCEL_OPTION);

        if (choice != JOptionPane.OK_OPTION) {
            return;
        }

        Role newRole = (Role) roleField.getSelectedItem();

        if (newRole == selected.getRole()) {
            return;
        }

        int confirmation = JOptionPane.showConfirmDialog(
                this,
                "Change " + selected.getUsername()
                        + "'s role to " + newRole + "?",
                "Confirm Role Change",
                JOptionPane.YES_NO_OPTION);

        if (confirmation != JOptionPane.YES_OPTION) {
            return;
        }

        try {

            User updated = new User(
                    selected.getId(),
                    selected.getUsername(),
                    selected.getFullName(),
                    newRole,
                    selected.getPasswordSalt(),
                    selected.getPasswordHash(),
                    selected.isActive());

            userRepository.save(updated);

            activityLog.record(
                    "Administrator",
                    "User role changed",
                    selected.getUsername() + ": "
                            + selected.getRole() + " -> " + newRole);

            refreshUsers();

            showMessage("User role updated.");

        } catch (RuntimeException exception) {
            showError(exception.getMessage());
        }
    }

    private void setSelectedUserActive(boolean active) {

        User selected = getSelectedUser();

        if (selected == null) {
            showError("Select a user first.");
            return;
        }

        if (selected.isActive() == active) {
            showMessage(active
                    ? "This account is already active."
                    : "This account is already deactivated.");
            return;
        }

        int confirmation = JOptionPane.showConfirmDialog(
                this,
                (active ? "Reactivate " : "Deactivate ")
                        + selected.getUsername() + "?",
                "Confirm Account Change",
                JOptionPane.YES_NO_OPTION);

        if (confirmation != JOptionPane.YES_OPTION) {
            return;
        }

        try {

            selected.setActive(active);
            userRepository.save(selected);

            activityLog.record(
                    "Administrator",
                    active ? "User reactivated" : "User deactivated",
                    selected.getUsername());

            refreshUsers();

        } catch (RuntimeException exception) {
            showError(exception.getMessage());
        }
    }

    private User getSelectedUser() {

        int selectedRow = userTable.getSelectedRow();

        if (selectedRow < 0) {
            return null;
        }

        int modelRow =
                userTable.convertRowIndexToModel(selectedRow);

        String id =
                userTableModel.getValueAt(modelRow, 0).toString();

        return userRepository.findById(id).orElse(null);
    }

    // -----------------------------------------------------------------
    // Role permissions
    // -----------------------------------------------------------------

    private JPanel createPermissionsTab() {

        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Select role:"));
        top.add(roleSelector);

        roleSelector.addActionListener(
                event -> loadPermissionsForSelectedRole());

        panel.add(top, BorderLayout.NORTH);

        for (int i = 0; i < Permission.values().length; i++) {

            Permission permission = Permission.values()[i];

            permissionBoxes[i] =
                    new JCheckBox(permission.name());

            permissionList.add(permissionBoxes[i]);
        }

        panel.add(new JScrollPane(permissionList), BorderLayout.CENTER);

        JButton saveButton = new JButton("Save Permissions");
        saveButton.addActionListener(
                event -> saveSelectedRolePermissions());

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.add(saveButton);

        panel.add(bottom, BorderLayout.SOUTH);

        return panel;
    }

    private void loadPermissionsForSelectedRole() {

        Role role = (Role) roleSelector.getSelectedItem();

        if (role == null || permissionBoxes[0] == null) {
            return;
        }

        Set<Permission> permissions =
                authorizationService.getPermissions(role);

        for (int i = 0; i < permissionBoxes.length; i++) {
            Permission permission = Permission.values()[i];

            permissionBoxes[i].setSelected(
                    permissions.contains(permission));

            permissionBoxes[i].setEnabled(
                    role != Role.ADMINISTRATOR);
        }
    }

    private void saveSelectedRolePermissions() {

        Role role = (Role) roleSelector.getSelectedItem();

        if (role == null) {
            return;
        }

        if (role == Role.ADMINISTRATOR) {
            showError(
                    "The administrator role must retain all permissions.");
            loadPermissionsForSelectedRole();
            return;
        }

        Set<Permission> selectedPermissions =
                EnumSet.noneOf(Permission.class);

        for (int i = 0; i < permissionBoxes.length; i++) {
            if (permissionBoxes[i].isSelected()) {
                selectedPermissions.add(Permission.values()[i]);
            }
        }

        int confirmation = JOptionPane.showConfirmDialog(
                this,
                "Save the selected permissions for " + role + "?",
                "Confirm Permission Changes",
                JOptionPane.YES_NO_OPTION);

        if (confirmation != JOptionPane.YES_OPTION) {
            return;
        }

        try {

            authorizationService.updatePermissions(
                    role, selectedPermissions);

            activityLog.record(
                    "Administrator",
                    "Role permissions changed",
                    "Updated permissions for " + role);

            showMessage("Permissions updated.");

        } catch (RuntimeException exception) {
            showError(exception.getMessage());
        }
    }

    // -----------------------------------------------------------------
    // System configuration
    // -----------------------------------------------------------------

    private JPanel createConfigurationTab() {

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(7, 7, 7, 7);
        gbc.anchor = GridBagConstraints.WEST;

        addConfigurationField(
                panel, gbc, 0, "Hospital name:", hospitalNameField);

        addConfigurationField(
                panel, gbc, 1, "Discount limit (%):",
                discountLimitSpinner);

        addConfigurationField(
                panel, gbc, 2, "Queue priority weight:",
                priorityWeightSpinner);

        addConfigurationField(
                panel, gbc, 3, "Queue waiting weight:",
                waitingWeightSpinner);

        addConfigurationField(
                panel, gbc, 4, "No-response limit:",
                noResponseSpinner);

        JButton saveButton = new JButton("Save Configuration");
        saveButton.addActionListener(
                event -> saveConfiguration());

        gbc.gridx = 1;
        gbc.gridy = 5;
        panel.add(saveButton, gbc);

        return panel;
    }

    private void addConfigurationField(
            JPanel panel,
            GridBagConstraints gbc,
            int row,
            String label,
            Component field) {

        gbc.gridy = row;
        gbc.gridx = 0;
        panel.add(new JLabel(label), gbc);

        gbc.gridx = 1;
        panel.add(field, gbc);
    }

    private void loadConfiguration() {

        hospitalNameField.setText(
                configuration.getHospitalName());

        discountLimitSpinner.setValue(
                configuration.getDiscountLimit());

        priorityWeightSpinner.setValue(
                configuration.getQueuePriorityWeight());

        waitingWeightSpinner.setValue(
                configuration.getQueueWaitingWeight());

        noResponseSpinner.setValue(
                configuration.getNoResponseLimit());
    }

    private void saveConfiguration() {

        try {

            configuration.update(
                    hospitalNameField.getText(),
                    ((Number) discountLimitSpinner.getValue())
                            .doubleValue(),
                    ((Number) priorityWeightSpinner.getValue())
                            .intValue(),
                    ((Number) waitingWeightSpinner.getValue())
                            .intValue(),
                    ((Number) noResponseSpinner.getValue())
                            .intValue());

            activityLog.record(
                    "Administrator",
                    "System configuration updated",
                    "Hospital settings were changed.");

            showMessage("Configuration saved.");

        } catch (RuntimeException exception) {
            showError(exception.getMessage());
        }
    }

    // -----------------------------------------------------------------
    // Activity log
    // -----------------------------------------------------------------

    private JPanel createActivityTab() {

        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JTable activityTable =
                new JTable(activityTableModel);

        activityTable.setAutoCreateRowSorter(true);

        panel.add(new JScrollPane(activityTable), BorderLayout.CENTER);

        JButton refreshButton = new JButton("Refresh Activity");
        refreshButton.addActionListener(
                event -> refreshActivity());

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.add(refreshButton);

        panel.add(bottom, BorderLayout.SOUTH);

        return panel;
    }

    private void refreshActivity() {

        activityTableModel.setRowCount(0);

        List<ActivityEntry> entries = activityLog.recent(200);

        for (ActivityEntry entry : entries) {
            activityTableModel.addRow(new Object[]{
                    entry.timestamp(),
                    entry.actor(),
                    entry.action(),
                    entry.details()
            });
        }
    }

    // -----------------------------------------------------------------
    // Dialog helpers
    // -----------------------------------------------------------------

    private void showMessage(String message) {

        JOptionPane.showMessageDialog(
                this,
                message,
                "CareFlow Administration",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private void showError(String message) {

        JOptionPane.showMessageDialog(
                this,
                message == null ? "An unexpected error occurred." : message,
                "Administration Error",
                JOptionPane.ERROR_MESSAGE);
    }
}