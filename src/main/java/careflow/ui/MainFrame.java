/* MainFrame.java - application shell shown after login: sidebar, header, cards, status, sign-out. */
package careflow.ui;

import careflow.domain.billing.Invoice;
import careflow.domain.billing.pricing.PriceCalculator;
import careflow.domain.care.Consultation;
import careflow.domain.pharmacy.Medication;
import careflow.domain.pharmacy.Prescription;
import careflow.domain.pharmacy.StockItem;
import careflow.persistence.Repository;
import careflow.platform.ActivityLog;
import careflow.platform.Clock;
import careflow.platform.EventBus;
import careflow.platform.IdGenerator;
import careflow.platform.VisitCompleted;
import careflow.security.AuthService;
import careflow.security.AuthorizationService;
import careflow.security.Permission;
import careflow.security.Role;
import careflow.security.User;
import careflow.service.ConsultationService;
import careflow.service.DispensingService;
import careflow.service.PaymentService;
import careflow.service.QueueService;
import careflow.ui.screens.BillingPanel;
import careflow.ui.screens.ConsultationPanel;
import careflow.ui.screens.PharmacyPanel;
import careflow.ui.screens.QueuePanel;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public final class MainFrame extends JFrame {

    public record Services(
            AuthorizationService authorization,
            Clock clock,
            EventBus events,
            ActivityLog activityLog,
            Repository<Medication, String> medications,
            Repository<StockItem, String> stock,
            Repository<Prescription, String> prescriptions,
            Repository<Invoice, String> invoices,
            DispensingService dispensing,
            PaymentService payments,
            PriceCalculator pricing,
            IdGenerator ids,
            QueueService queueService,
            ConsultationService consultations) {
    }
    private static final Color SIDEBAR_BG = new Color(0x0F, 0x17, 0x2A);
    private static final Color SIDEBAR_HOVER = new Color(0x1E, 0x29, 0x3B);
    private static final Color SIDEBAR_TEXT = new Color(0xCB, 0xD5, 0xE1);
    private static final Color ACCENT = new Color(0x25, 0x63, 0xEB);
    private static final Color PAGE_BG = new Color(0xF1, 0xF5, 0xF9);
    private static final Color TEXT_DARK = new Color(0x0F, 0x17, 0x2A);
    private static final Color TEXT_MUTED = new Color(0x64, 0x74, 0x8B);
    private static final Color BORDER = new Color(0xE2, 0xE8, 0xF0);
    private static final DateTimeFormatter CLOCK_FORMAT =
            DateTimeFormatter.ofPattern("EEE, dd MMM yyyy  HH:mm");
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private final AuthService authService;
    private final User user;
    private final Services services;
    private final Runnable onSignOut;

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cardHost = new JPanel(cardLayout);
    private final JPanel navPanel = new JPanel();
    private final Map<String, NavEntry> entries = new LinkedHashMap<>();
    private final Map<String, JButton> navButtons = new LinkedHashMap<>();

    private final JLabel headerTitle = new JLabel("Dashboard");
    private final JLabel headerSubtitle = new JLabel("Overview");
    private final JLabel statusLeft = new JLabel("Ready");
    private final JLabel statusRight = new JLabel(" ");
    private String activeKey;
    private DashboardCard dashboardCard;

    private record NavEntry(String title, String subtitle, Runnable refresh) {
    }

    public MainFrame(AuthService authService, User user, Services services, Runnable onSignOut) {
        this.authService = Objects.requireNonNull(authService, "authService");
        this.user = Objects.requireNonNull(user, "user");
        this.services = Objects.requireNonNull(services, "services");
        this.onSignOut = onSignOut == null ? () -> { } : onSignOut;

        configureWindow();
        setContentPane(buildRoot());
        buildScreens();

        String firstKey = entries.keySet().stream().findFirst().orElse(null);
        if (firstKey != null) {
            showScreen(firstKey);
        }

        Timer clockTimer = new Timer(30_000, event -> updateClockLabel());
        clockTimer.setRepeats(true);
        clockTimer.start();
    }

    private void configureWindow() {
        setTitle("CareFlow - Smart Hospital Management System");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1000, 640));
        setSize(1280, 800);
        setLocationRelativeTo(null);
    }

    private JPanel buildRoot() {
        JPanel root = new JPanel(new BorderLayout());
        root.add(buildSidebar(), BorderLayout.WEST);

        JPanel workspace = new JPanel(new BorderLayout());
        workspace.add(buildHeader(), BorderLayout.NORTH);
        cardHost.setBackground(PAGE_BG);
        workspace.add(cardHost, BorderLayout.CENTER);
        workspace.add(buildStatusStrip(), BorderLayout.SOUTH);

        root.add(workspace, BorderLayout.CENTER);
        return root;
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(SIDEBAR_BG);
        sidebar.setPreferredSize(new Dimension(236, 0));
        sidebar.setBorder(new EmptyBorder(22, 12, 16, 12));

        JLabel brand = new JLabel("CareFlow");
        brand.setForeground(Color.WHITE);
        brand.setFont(new Font("SansSerif", Font.BOLD, 24));
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(brand);

        JLabel tagline = new JLabel("Smart Hospital Management");
        tagline.setForeground(new Color(0x94, 0xA3, 0xB8));
        tagline.setFont(new Font("SansSerif", Font.PLAIN, 11));
        tagline.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(tagline);
        sidebar.add(Box.createVerticalStrut(18));

        JPanel profile = new JPanel();
        profile.setLayout(new BoxLayout(profile, BoxLayout.Y_AXIS));
        profile.setBackground(SIDEBAR_HOVER);
        profile.setBorder(new EmptyBorder(10, 12, 10, 12));
        profile.setAlignmentX(Component.LEFT_ALIGNMENT);
        profile.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));

        JLabel name = new JLabel(user.getFullName());
        name.setForeground(Color.WHITE);
        name.setFont(new Font("SansSerif", Font.BOLD, 13));
        name.setAlignmentX(Component.LEFT_ALIGNMENT);
        profile.add(name);

        JLabel role = new JLabel(prettyRole(user.getRole()));
        role.setForeground(new Color(0x93, 0xC5, 0xFD));
        role.setFont(new Font("SansSerif", Font.PLAIN, 11));
        role.setAlignmentX(Component.LEFT_ALIGNMENT);
        profile.add(role);
        sidebar.add(profile);
        sidebar.add(Box.createVerticalStrut(18));

        JLabel section = new JLabel("WORKSPACE");
        section.setForeground(new Color(0x64, 0x74, 0x8B));
        section.setFont(new Font("SansSerif", Font.BOLD, 10));
        section.setBorder(new EmptyBorder(0, 8, 0, 0));
        section.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(section);
        sidebar.add(Box.createVerticalStrut(8));

        navPanel.setLayout(new BoxLayout(navPanel, BoxLayout.Y_AXIS));
        navPanel.setOpaque(false);
        navPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(navPanel);
        sidebar.add(Box.createVerticalGlue());

        JButton signOutButton = createNavButton("Sign out", null);
        signOutButton.addActionListener(event -> signOut());
        sidebar.add(signOutButton);
        return sidebar;
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setBackground(Color.WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 1, 0, BORDER),
                new EmptyBorder(14, 22, 14, 22)));

        headerTitle.setFont(new Font("SansSerif", Font.BOLD, 22));
        headerTitle.setForeground(TEXT_DARK);
        headerSubtitle.setFont(new Font("SansSerif", Font.PLAIN, 12));
        headerSubtitle.setForeground(TEXT_MUTED);

        JPanel titles = new JPanel(new GridLayout(2, 1, 0, 2));
        titles.setOpaque(false);
        titles.add(headerTitle);
        titles.add(headerSubtitle);
        header.add(titles, BorderLayout.WEST);

        JLabel account = new JLabel("<html><div style='text-align:right'><b>"
                + escapeHtml(user.getFullName()) + "</b><br><span style='color:#64748b'>"
                + escapeHtml(user.getUsername()) + " &middot; " + prettyRole(user.getRole())
                + "</span></div></html>");
        account.setFont(new Font("SansSerif", Font.PLAIN, 12));
        account.setForeground(TEXT_DARK);
        header.add(account, BorderLayout.EAST);
        return header;
    }

    private JPanel buildStatusStrip() {
        JPanel status = new JPanel(new BorderLayout());
        status.setBackground(new Color(0xF8, 0xFA, 0xFC));
        status.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(1, 0, 0, 0, BORDER),
                new EmptyBorder(6, 22, 6, 22)));

        statusLeft.setFont(new Font("SansSerif", Font.PLAIN, 11));
        statusLeft.setForeground(TEXT_MUTED);
        statusRight.setFont(new Font("SansSerif", Font.PLAIN, 11));
        statusRight.setForeground(TEXT_MUTED);

        status.add(statusLeft, BorderLayout.WEST);
        status.add(statusRight, BorderLayout.EAST);
        updateClockLabel();
        return status;
    }

    private void buildScreens() {
        if (canAny(Permission.VIEW_DASHBOARD)) {
            dashboardCard = new DashboardCard(services);
            register("dashboard", "Dashboard",
                    "Clinic overview, low-stock alerts and recent activity",
                    dashboardCard, dashboardCard::refresh);
        }
        if (canAny(Permission.VIEW_PATIENTS)) {
            register("patients", "Patients", "Patient registry and contact details",
                    placeholder("Patients", "This screen is assigned to Member B and is not implemented yet."),
                    () -> { });
        }
        if (canAny(Permission.VIEW_DOCTORS)) {
            register("doctors", "Doctors", "Doctors, departments and schedules",
                    placeholder("Doctors", "This screen is assigned to Member B and is not implemented yet."),
                    () -> { });
        }
        if (canAny(Permission.VIEW_APPOINTMENTS)) {
            register("appointments", "Appointments", "Book, reschedule and cancel visits",
                    placeholder("Appointments", "This screen is assigned to Member B and is not implemented yet."),
                    () -> { });
        }
        if (canAny(Permission.VIEW_QUEUE)) {
            QueuePanel panel = new QueuePanel(services.queueService(), services.events());
            register("queue", "Queue", "Check-ins, waiting list and call next",
                    panel, panel::refresh);
        }
        if (canAny(Permission.VIEW_MEDICAL_RECORDS, Permission.MANAGE_MEDICAL_RECORDS)) {
            ConsultationPanel panel = new ConsultationPanel(services.consultations(), this::completeVisit);
            register("consultation", "Consultation", "Clinical notes, history and prescriptions",
                    panel, panel::refresh);
        }
        if (canAny(Permission.VIEW_INVENTORY, Permission.MANAGE_INVENTORY, Permission.DISPENSE_MEDICATION)) {
            PharmacyPanel panel = new PharmacyPanel(services.medications(), services.stock(),
                    services.dispensing(), services.events());
            register("pharmacy", "Pharmacy", "Medication catalogue, stock and prescriptions",
                    panel, panel::refresh);
        }
        if (canAny(Permission.VIEW_BILLING, Permission.MANAGE_BILLING)) {
            BillingPanel panel = new BillingPanel(services.invoices(), services.payments(),
                    services.pricing(), services.events(), services.ids(), services.clock());
            register("billing", "Billing", "Invoices, charges and payments",
                    panel, panel::refresh);
        }
        if (canAny(Permission.VIEW_REPORTS)) {
            register("reports", "Reports", "Daily, revenue and stock reports",
                    placeholder("Reports", "This screen is assigned to Member A and is not implemented yet."),
                    () -> { });
        }
        if (canAny(Permission.MANAGE_USERS, Permission.MANAGE_STAFF, Permission.MANAGE_CONFIGURATION)) {
            register("administration", "Administration", "Users, permissions and activity log",
                    placeholder("Administration", "This screen is assigned to Member A and is not implemented yet."),
                    () -> { });
        }
    }

    private void register(String key, String title, String subtitle, JComponent card, Runnable refresh) {
        entries.put(key, new NavEntry(title, subtitle, refresh));
        cardHost.add(card, key);

        JButton button = createNavButton(title, key);
        button.addActionListener(event -> showScreen(key));
        navButtons.put(key, button);
        navPanel.add(button);
        navPanel.add(Box.createVerticalStrut(4));
    }

    private JButton createNavButton(String text, String key) {
        JButton button = new JButton(text);
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        button.setPreferredSize(new Dimension(212, 38));
        button.setFont(new Font("SansSerif", Font.PLAIN, 14));
        button.setForeground(SIDEBAR_TEXT);
        button.setBackground(key == null ? new Color(0x1E, 0x29, 0x3B) : SIDEBAR_BG);
        button.setBorder(new EmptyBorder(8, 14, 8, 14));
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setContentAreaFilled(true);
        button.setOpaque(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent event) {
                if (key != null && !key.equals(activeKey)) {
                    button.setBackground(SIDEBAR_HOVER);
                }
            }

            @Override
            public void mouseExited(MouseEvent event) {
                if (key != null && !key.equals(activeKey)) {
                    button.setBackground(SIDEBAR_BG);
                }
            }
        });
        return button;
    }

    private void showScreen(String key) {
        NavEntry entry = entries.get(key);
        if (entry == null) {
            return;
        }
        activeKey = key;
        styleNavButtons();
        headerTitle.setText(entry.title());
        headerSubtitle.setText(entry.subtitle());
        cardLayout.show(cardHost, key);
        statusLeft.setText("Module: " + entry.title() + "  |  " + prettyRole(user.getRole()) + " session");
        try {
            entry.refresh().run();
        } catch (RuntimeException failure) {
            statusLeft.setText("Could not refresh " + entry.title() + ": " + failure.getMessage());
        }
    }

    private void styleNavButtons() {
        for (Map.Entry<String, JButton> entry : navButtons.entrySet()) {
            boolean active = entry.getKey().equals(activeKey);
            JButton button = entry.getValue();
            button.setBackground(active ? ACCENT : SIDEBAR_BG);
            button.setForeground(active ? Color.WHITE : SIDEBAR_TEXT);
            button.setFont(new Font("SansSerif", active ? Font.BOLD : Font.PLAIN, 14));
        }
    }

    private void signOut() {
        int choice = JOptionPane.showConfirmDialog(this, "Sign out of CareFlow?", "Sign out",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        authService.logout();
        dispose();
        onSignOut.run();
    }

    private void completeVisit(String appointmentId, String diagnosis, List<String> vitals,
            List<String> tests, List<String> prescriptionItems) {
        if (appointmentId == null || appointmentId.isBlank()) {
            throw new IllegalArgumentException("Appointment ID is required.");
        }
        if (diagnosis == null || diagnosis.isBlank()) {
            throw new IllegalArgumentException("Diagnosis is required before completing a visit.");
        }

        Map<String, Integer> lines = new LinkedHashMap<>();
        if (prescriptionItems != null) {
            for (String raw : prescriptionItems) {
                if (raw == null || raw.isBlank()) {
                    continue;
                }
                int separator = raw.lastIndexOf(':');
                if (separator <= 0 || separator == raw.length() - 1) {
                    throw new IllegalArgumentException("Prescription line must look like CODE:QTY.");
                }
                String code = raw.substring(0, separator).trim();
                int quantity;
                try {
                    quantity = Integer.parseInt(raw.substring(separator + 1).trim());
                } catch (NumberFormatException invalid) {
                    throw new IllegalArgumentException("Quantity for " + code + " must be a whole number.");
                }
                if (code.isEmpty() || quantity <= 0) {
                    throw new IllegalArgumentException("Prescription lines need a code and a positive quantity.");
                }
                lines.merge(code, quantity, Integer::sum);
            }
        }

        // Member B/C's appointment and facade modules are still stubs, so walk-ins use stable placeholders.
        String patientId = "WALK-IN";
        String doctorId = "UNASSIGNED";
        String cleanAppointment = appointmentId.trim();

        Consultation consultation = services.consultations().start(cleanAppointment, patientId, doctorId);
        try {
            if (vitals != null) {
                for (String vital : vitals) {
                    services.consultations().saveVitals(consultation.getId(), vital);
                }
            }
            if (tests != null) {
                services.consultations().addTests(consultation.getId(), tests);
            }
            services.consultations().saveDiagnosis(consultation.getId(), diagnosis.trim());
            if (!lines.isEmpty()) {
                Prescription prescription = new Prescription(services.ids().next("RX"), cleanAppointment, patientId);
                for (Map.Entry<String, Integer> line : lines.entrySet()) {
                    prescription.addItem(line.getKey(), line.getValue());
                }
                services.prescriptions().save(prescription);
            }
            services.consultations().complete(consultation.getId());
            services.events().publish(new VisitCompleted(cleanAppointment, patientId, doctorId,
                    consultation.getId(), services.clock().now()));
        } catch (RuntimeException failure) {
            services.consultations().revertConsultation(consultation.getId());
            throw failure;
        }
    }

    private JPanel placeholder(String title, String message) {
        JPanel wrapper = new JPanel(new GridBagLayout());
        wrapper.setBackground(PAGE_BG);

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                new EmptyBorder(28, 34, 28, 34)));

        JLabel heading = new JLabel(title);
        heading.setFont(new Font("SansSerif", Font.BOLD, 20));
        heading.setForeground(TEXT_DARK);
        heading.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(heading);
        card.add(Box.createVerticalStrut(8));

        JLabel note = new JLabel("<html><div style='width:360px;text-align:center'>"
                + escapeHtml(message) + "</div></html>");
        note.setFont(new Font("SansSerif", Font.PLAIN, 13));
        note.setForeground(TEXT_MUTED);
        note.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(note);

        wrapper.add(card);
        return wrapper;
    }

    private boolean canAny(Permission... permissions) {
        for (Permission permission : permissions) {
            if (services.authorization().hasPermission(user, permission)) {
                return true;
            }
        }
        return false;
    }

    private void updateClockLabel() {
        statusRight.setText(CLOCK_FORMAT.format(services.clock().now()));
    }

    private static String prettyRole(Role role) {
        String raw = role.name().toLowerCase(Locale.ROOT);
        return Character.toUpperCase(raw.charAt(0)) + raw.substring(1).replace('_', ' ');
    }

    private static String escapeHtml(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
