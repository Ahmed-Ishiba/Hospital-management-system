/*
 * QueuePanel.java - the reception/queue screen.
 * Accepts appointment and priority to check a patient in, shows the waiting list ordered
 * by QueuePriorityPolicy with per-doctor counts, and offers Call Next and Mark No-Show.
 */
package careflow.ui.screens;

import careflow.domain.care.Priority;
import careflow.domain.care.QueueEntry;
import careflow.platform.EventBus;
import careflow.platform.VisitCompleted;
import careflow.service.QueueService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class QueuePanel extends JPanel {

    private final QueueService queueService;
    private final Map<String, String> appointmentDoctorMap = new HashMap<>();

    // Check-in form fields
    private final JTextField appointmentIdField = new JTextField(10);
    private final JTextField doctorIdField = new JTextField(8);
    private final JComboBox<Priority> priorityBox = new JComboBox<>(Priority.values());

    // Token display & waiting counts
    private final JLabel currentTokenLabel = new JLabel("Current Token: -");
    private final JLabel totalWaitingLabel = new JLabel("Total Waiting: 0");
    private final JLabel doctorWaitingLabel = new JLabel("Per Doctor: None");

    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[] { "Entry ID", "Token", "Appointment", "Doctor", "Priority", "Arrival #", "Calls", "Status" },
            0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable queueTable = new JTable(tableModel);

    public QueuePanel(QueueService queueService) {
        this(queueService, null);
    }

    public QueuePanel(QueueService queueService, EventBus events) {
        this.queueService = Objects.requireNonNull(queueService, "queueService must not be null");

        setLayout(new BorderLayout(0, 8));
        setBorder(new EmptyBorder(10, 10, 10, 10));

        queueTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        queueTable.setRowHeight(24);
        queueTable.setFillsViewportHeight(true);

        add(buildTopSection(), BorderLayout.NORTH);
        add(new JScrollPane(queueTable), BorderLayout.CENTER);
        add(buildBottomSection(), BorderLayout.SOUTH);

        if (events != null) {
            events.subscribe(VisitCompleted.class, event -> SwingUtilities.invokeLater(this::refresh));
        }

        refresh();
    }

    /**
     * Re-reads the waiting queue; called by MainFrame when switching screens.
     */
    public void refresh() {
        refreshView();
    }

    private JPanel buildTopSection() {
        JPanel wrapper = new JPanel(new BorderLayout(0, 6));

        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        form.setBorder(BorderFactory.createTitledBorder("Check-In Form"));

        form.add(new JLabel("Appointment ID:"));
        form.add(appointmentIdField);

        form.add(new JLabel("Doctor ID:"));
        form.add(doctorIdField);

        form.add(new JLabel("Priority:"));
        form.add(priorityBox);

        JButton checkInBtn = new JButton("Check In");
        checkInBtn.addActionListener(e -> handleCheckIn());
        form.add(checkInBtn);

        JPanel statsBar = new JPanel(new BorderLayout(10, 4));
        statsBar.setBorder(new EmptyBorder(2, 4, 2, 4));

        currentTokenLabel.setFont(currentTokenLabel.getFont().deriveFont(Font.BOLD, 15f));
        statsBar.add(currentTokenLabel, BorderLayout.WEST);

        JPanel countsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        countsPanel.add(totalWaitingLabel);
        countsPanel.add(doctorWaitingLabel);
        statsBar.add(countsPanel, BorderLayout.EAST);

        wrapper.add(form, BorderLayout.NORTH);
        wrapper.add(statsBar, BorderLayout.SOUTH);
        return wrapper;
    }

    private JPanel buildBottomSection() {
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));

        JButton noShowBtn = new JButton("Mark No-Show");
        noShowBtn.addActionListener(e -> handleMarkNoShow());

        JButton callNextBtn = new JButton("Call Next");
        callNextBtn.addActionListener(e -> handleCallNext());

        buttons.add(noShowBtn);
        buttons.add(callNextBtn);
        return buttons;
    }

    private void handleCheckIn() {
        String appointmentId = appointmentIdField.getText().trim();
        String doctorId = doctorIdField.getText().trim();
        Priority priority = (Priority) priorityBox.getSelectedItem();

        if (appointmentId.isEmpty()) {
            showMessage("Appointment ID is required.");
            return;
        }
        if (doctorId.isEmpty()) {
            showMessage("Doctor ID is required.");
            return;
        }

        try {
            QueueEntry entry = queueService.checkIn(appointmentId, priority);
            appointmentDoctorMap.put(entry.getAppointmentId(), doctorId);
            appointmentIdField.setText("");
            refresh();
        } catch (RuntimeException ex) {
            showMessage(ex.getMessage());
        }
    }

    private void handleCallNext() {
        QueueEntry next = queueService.callNext();
        if (next == null) {
            currentTokenLabel.setText("Current Token: -");
            showMessage("No waiting patients in the queue.");
        } else {
            String doctorId = appointmentDoctorMap.getOrDefault(next.getAppointmentId(), "-");
            currentTokenLabel.setText("Current Token: " + next.getToken() + " (Doctor: " + doctorId + ")");
        }
        refresh();
    }

    private void handleMarkNoShow() {
        int selectedRow = queueTable.getSelectedRow();
        if (selectedRow < 0) {
            showMessage("Select a patient in the queue table first.");
            return;
        }

        String entryId = String.valueOf(tableModel.getValueAt(selectedRow, 0));
        try {
            queueService.markNoShow(entryId);
            refresh();
        } catch (RuntimeException ex) {
            showMessage(ex.getMessage());
        }
    }

    public void refreshView() {
        List<QueueEntry> orderedWaiting = queueService.waiting();
        totalWaitingLabel.setText("Total Waiting: " + orderedWaiting.size());

        Map<String, Integer> countPerDoctor = new LinkedHashMap<>();
        tableModel.setRowCount(0);

        for (QueueEntry entry : orderedWaiting) {
            String doctorId = appointmentDoctorMap.getOrDefault(entry.getAppointmentId(), "Unassigned");
            countPerDoctor.put(doctorId, countPerDoctor.getOrDefault(doctorId, 0) + 1);

            tableModel.addRow(new Object[] {
                    entry.getId(),
                    entry.getToken(),
                    entry.getAppointmentId(),
                    doctorId,
                    entry.getPriority(),
                    entry.getArrivalSeq(),
                    entry.getCallCount(),
                    entry.getStatus()
            });
        }

        doctorWaitingLabel.setText("Per Doctor: " + formatDoctorCounts(countPerDoctor));
    }

    private String formatDoctorCounts(Map<String, Integer> counts) {
        if (counts.isEmpty()) {
            return "None";
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            if (!sb.isEmpty()) {
                sb.append(" | ");
            }
            sb.append(entry.getKey()).append(": ").append(entry.getValue());
        }
        return sb.toString();
    }

    private void showMessage(String message) {
        JOptionPane.showMessageDialog(this, message, "Queue", JOptionPane.WARNING_MESSAGE);
    }
}