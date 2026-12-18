package careflow.ui.screens;

// Displays KPI cards, weekly revenue, today's schedule, low stock, and recent activity.

import careflow.dashboard.DashboardService;
import careflow.domain.billing.PaymentReceived;
import careflow.domain.pharmacy.PrescriptionDispensed;
import careflow.domain.pharmacy.StockLow;
import careflow.platform.ActivityEntry;
import careflow.platform.EventBus;
import careflow.ui.theme.Theme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class DashboardPanel extends JPanel {

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm");

    private final DashboardService dashboardService;

    private final JLabel patientsValue = new JLabel("—");
    private final JLabel appointmentsValue = new JLabel("—");
    private final JLabel queueValue = new JLabel("—");
    private final JLabel revenueValue = new JLabel("—");

    private final DefaultListModel<String> activityModel =
            new DefaultListModel<>();

    private final DefaultListModel<String> scheduleModel =
            new DefaultListModel<>();

    private final DefaultListModel<String> stockModel =
            new DefaultListModel<>();

    private final RevenueChart revenueChart = new RevenueChart();

    private final JLabel statusLabel = new JLabel(" ");

    public DashboardPanel(
            DashboardService dashboardService,
            EventBus eventBus) {

        if (dashboardService == null || eventBus == null) {
            throw new IllegalArgumentException(
                    "DashboardService and EventBus cannot be null"
            );
        }

        this.dashboardService = dashboardService;

        setLayout(new BorderLayout(Theme.GAP_MEDIUM, Theme.GAP_MEDIUM));
        setBackground(Theme.BACKGROUND);
        setBorder(new EmptyBorder(Theme.GAP_MEDIUM,
                Theme.GAP_MEDIUM, Theme.GAP_MEDIUM, Theme.GAP_MEDIUM));

        buildDashboard();

        eventBus.subscribe(
                PaymentReceived.class,
                event -> refreshOnUiThread()
        );

        eventBus.subscribe(
                PrescriptionDispensed.class,
                event -> refreshOnUiThread()
        );

        eventBus.subscribe(
                StockLow.class,
                event -> refreshOnUiThread()
        );

        refresh();
    }

    private void buildDashboard() {
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);

        JLabel title = new JLabel("Dashboard");
        title.setFont(Theme.TITLE_FONT);
        title.setForeground(Theme.TEXT);

        JButton refreshButton = Theme.secondaryButton("Refresh");
        refreshButton.addActionListener(event -> refresh());

        top.add(title, BorderLayout.WEST);
        top.add(refreshButton, BorderLayout.EAST);

        JPanel metrics = new JPanel(new GridLayout(1, 4, 12, 0));
        metrics.setOpaque(false);

        metrics.add(metricCard("Total Patients", patientsValue));
        metrics.add(metricCard("Today's Appointments", appointmentsValue));
        metrics.add(metricCard("Waiting Queue", queueValue));
        metrics.add(metricCard("Today's Revenue", revenueValue));

        JPanel upper = new JPanel(new BorderLayout(0, Theme.GAP_MEDIUM));
        upper.setOpaque(false);
        upper.add(top, BorderLayout.NORTH);
        upper.add(metrics, BorderLayout.CENTER);

        JPanel lower = new JPanel(new GridLayout(2, 2, 12, 12));
        lower.setOpaque(false);

        lower.add(section("Weekly Revenue", revenueChart));
        lower.add(section("Today's Schedule", new JList<>(scheduleModel)));
        lower.add(section("Low Stock", new JList<>(stockModel)));
        lower.add(section("Recent Activity", new JList<>(activityModel)));

        JPanel center = new JPanel(new BorderLayout(0, Theme.GAP_MEDIUM));
        center.setOpaque(false);
        center.add(upper, BorderLayout.NORTH);
        center.add(lower, BorderLayout.CENTER);

        statusLabel.setForeground(Theme.MUTED_TEXT);
        statusLabel.setFont(Theme.SMALL_FONT);

        add(center, BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);
    }

    private JPanel metricCard(String title, JLabel value) {
        JPanel card = Theme.card();
        card.setLayout(new BorderLayout(0, 10));

        JLabel heading = new JLabel(title);
        heading.setFont(Theme.BODY_FONT);
        heading.setForeground(Theme.MUTED_TEXT);

        value.setFont(new Font("SansSerif", Font.BOLD, 25));
        value.setForeground(Theme.PRIMARY);

        card.add(heading, BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);

        return card;
    }

    private JPanel section(String title, JComponent content) {
        JPanel panel = Theme.card();
        panel.setLayout(new BorderLayout(0, Theme.GAP_SMALL));

        JLabel heading = Theme.sectionHeader(title);

        content.setFont(Theme.BODY_FONT);
        content.setBackground(Theme.SURFACE);

        if (content instanceof JList<?> list) {
            list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        }

        panel.add(heading, BorderLayout.NORTH);
        panel.add(new JScrollPane(content), BorderLayout.CENTER);

        return panel;
    }

    public void refresh() {
        try {
            Map<String, Object> metrics = dashboardService.getMetrics();

            patientsValue.setText(
                    formatNumber(metrics.get("patients.total"))
            );

            appointmentsValue.setText(
                    formatNumber(metrics.get("appointments.today"))
            );

            queueValue.setText(
                    formatNumber(metrics.get("queue.waiting"))
            );

            revenueValue.setText(
                    formatMoney(metrics.get("revenue.today"))
            );

            refreshSchedule();
            refreshLowStock();
            refreshActivity();

            revenueChart.setRevenue(dashboardService.getWeeklyRevenue());

            statusLabel.setText("Dashboard updated");

        } catch (RuntimeException exception) {
            statusLabel.setText(
                    "Unable to refresh dashboard: " + exception.getMessage()
            );
        }
    }

    private void refreshSchedule() {
        scheduleModel.clear();

        List<?> schedule = dashboardService.getTodaySchedule();

        if (schedule.isEmpty()) {
            scheduleModel.addElement("No schedule data available");
            return;
        }

        for (Object item : schedule) {
            scheduleModel.addElement(String.valueOf(item));
        }
    }

    private void refreshLowStock() {
        stockModel.clear();

        List<?> lowStockItems = dashboardService.getLowStockItems();

        if (lowStockItems.isEmpty()) {
            stockModel.addElement("No low-stock items reported");
            return;
        }

        for (Object item : lowStockItems) {
            stockModel.addElement(String.valueOf(item));
        }
    }

    private void refreshActivity() {
        activityModel.clear();

        List<ActivityEntry> entries =
                dashboardService.getRecentActivity(10);

        if (entries.isEmpty()) {
            activityModel.addElement("No recent activity");
            return;
        }

        for (ActivityEntry entry : entries) {
            String time = entry.timestamp().format(TIME_FORMAT);

            activityModel.addElement(
                    time + " | " + entry.actor()
                            + " | " + entry.action()
                            + " - " + entry.details()
            );
        }
    }

    private String formatNumber(Object value) {
        if (value instanceof Number number) {
            return NumberFormat.getIntegerInstance().format(number);
        }

        return "—";
    }

    private String formatMoney(Object value) {
        if (value instanceof BigDecimal amount) {
            return amount.setScale(2, BigDecimal.ROUND_HALF_UP)
                    + " EGP";
        }

        if (value instanceof Number number) {
            return String.format(
                    Locale.US,
                    "%.2f EGP",
                    number.doubleValue()
            );
        }

        return "—";
    }

    private void refreshOnUiThread() {
        SwingUtilities.invokeLater(this::refresh);
    }

    private static class RevenueChart extends JPanel {

        private Map<?, ?> revenue = Map.of();

        RevenueChart() {
            setBackground(Theme.SURFACE);
            setPreferredSize(new Dimension(300, 170));
        }

        void setRevenue(Map<?, ?> revenue) {
            this.revenue = revenue == null ? Map.of() : revenue;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);

            Graphics2D g = (Graphics2D) graphics.create();

            try {
                g.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON
                );

                if (revenue.isEmpty()) {
                    g.setColor(Theme.MUTED_TEXT);
                    g.drawString(
                            "No weekly revenue data available",
                            15,
                            getHeight() / 2
                    );
                    return;
                }

                int left = 35;
                int bottom = getHeight() - 30;
                int chartHeight = getHeight() - 55;
                int chartWidth = getWidth() - 55;

                double maximum = revenue.values().stream()
                        .filter(Number.class::isInstance)
                        .map(Number.class::cast)
                        .mapToDouble(Number::doubleValue)
                        .max()
                        .orElse(0.0);

                if (maximum <= 0) {
                    maximum = 1;
                }

                g.setColor(Theme.BORDER);
                g.drawLine(left, 15, left, bottom);
                g.drawLine(left, bottom, left + chartWidth, bottom);

                int count = revenue.size();
                int slotWidth = Math.max(1, chartWidth / count);
                int barWidth = Math.max(8, slotWidth / 2);

                int index = 0;

                for (Map.Entry<?, ?> entry : revenue.entrySet()) {
                    if (!(entry.getValue() instanceof Number number)) {
                        continue;
                    }

                    int barHeight = (int) (
                            number.doubleValue() / maximum * chartHeight
                    );

                    int x = left + index * slotWidth
                            + (slotWidth - barWidth) / 2;

                    int y = bottom - barHeight;

                    g.setColor(Theme.PRIMARY);
                    g.fillRoundRect(
                            x,
                            y,
                            barWidth,
                            barHeight,
                            6,
                            6
                    );

                    String label = entry.getKey() instanceof LocalDate date
                            ? date.getDayOfWeek().name().substring(0, 3)
                            : String.valueOf(entry.getKey());

                    g.setColor(Theme.MUTED_TEXT);
                    g.setFont(Theme.SMALL_FONT);

                    g.drawString(
                            label,
                            x - 3,
                            bottom + 17
                    );

                    index++;
                }

            } finally {
                g.dispose();
            }
        }
    }
}