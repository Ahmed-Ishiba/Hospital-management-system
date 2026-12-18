package careflow.ui.screens;

import careflow.report.ReportGenerator;
import careflow.report.ReportQuery;
import careflow.report.ReportResult;
import careflow.report.ReportRow;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class ReportsPanel extends JPanel {

    private final Map<String, ReportGenerator> reports =
            new LinkedHashMap<>();

    private final JComboBox<String> reportSelector =
            new JComboBox<>();

    private final JSpinner startDateSpinner =
            createDateSpinner();

    private final JSpinner endDateSpinner =
            createDateSpinner();

    private final JTextField filterField =
            new JTextField(15);

    private final JComboBox<String> filterColumn =
            new JComboBox<>(new String[]{
                    "category",
                    "reference",
                    "description",
                    "status"
            });

    private final JComboBox<String> sortColumn =
            new JComboBox<>(new String[]{
                    "date",
                    "category",
                    "reference",
                    "description",
                    "amount",
                    "status"
            });

    private final JCheckBox ascending =
            new JCheckBox("Ascending", true);

    private final JTable table =
            new JTable();

    private final JLabel statusLabel =
            new JLabel("Select a report and generate it.");

    private ReportResult currentResult;

    public ReportsPanel() {

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        add(createControls(), BorderLayout.NORTH);

        table.setFillsViewportHeight(true);
        table.setAutoCreateRowSorter(true);

        add(new JScrollPane(table), BorderLayout.CENTER);

        add(statusLabel, BorderLayout.SOUTH);

        setTodayAsDefault();
    }

    public void registerReport(ReportGenerator report) {

        Objects.requireNonNull(report, "report");

        if (reports.containsKey(report.getTitle())) {
            throw new IllegalArgumentException(
                    "A report with this title is already registered.");
        }

        reports.put(report.getTitle(), report);
        reportSelector.addItem(report.getTitle());
    }

    private JPanel createControls() {

        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();

        gbc.insets = new Insets(4, 5, 4, 5);
        gbc.anchor = GridBagConstraints.WEST;

        int row = 0;

        addControl(panel, gbc, row++, "Report:", reportSelector);
        addControl(panel, gbc, row++, "Start date:", startDateSpinner);
        addControl(panel, gbc, row++, "End date:", endDateSpinner);
        addControl(panel, gbc, row++, "Filter column:", filterColumn);
        addControl(panel, gbc, row++, "Filter value:", filterField);
        addControl(panel, gbc, row++, "Sort by:", sortColumn);
        addControl(panel, gbc, row++, "", ascending);

        JButton generateButton =
                new JButton("Generate Report");

        generateButton.addActionListener(event -> generateReport());

        JButton exportButton =
                new JButton("Export CSV");

        exportButton.addActionListener(event -> exportReport());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(generateButton);
        buttons.add(exportButton);

        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 2;

        panel.add(buttons, gbc);

        return panel;
    }

    private void addControl(
            JPanel panel,
            GridBagConstraints gbc,
            int row,
            String label,
            Component component) {

        gbc.gridy = row;
        gbc.gridwidth = 1;

        gbc.gridx = 0;
        panel.add(new JLabel(label), gbc);

        gbc.gridx = 1;
        panel.add(component, gbc);
    }

    private JSpinner createDateSpinner() {

        SpinnerDateModel model =
                new SpinnerDateModel();

        JSpinner spinner =
                new JSpinner(model);

        spinner.setEditor(
                new JSpinner.DateEditor(spinner, "yyyy-MM-dd"));

        return spinner;
    }

    private void setTodayAsDefault() {

        java.util.Date today =
                java.util.Date.from(
                        LocalDate.now()
                                .atStartOfDay(ZoneId.systemDefault())
                                .toInstant());

        startDateSpinner.setValue(today);
        endDateSpinner.setValue(today);
    }

    private LocalDate getDate(JSpinner spinner) {

        java.util.Date date =
                (java.util.Date) spinner.getValue();

        return date.toInstant()
                .atZone(ZoneId.systemDefault())
                .toLocalDate();
    }

    private void generateReport() {

        String selectedTitle =
                (String) reportSelector.getSelectedItem();

        if (selectedTitle == null) {
            showMessage("No report is registered.");
            return;
        }

        try {

            LocalDate startDate = getDate(startDateSpinner);
            LocalDate endDate = getDate(endDateSpinner);

            Map<String, String> filters =
                    new LinkedHashMap<>();

            String filterValue =
                    filterField.getText().trim();

            if (!filterValue.isEmpty()) {
                filters.put(
                        (String) filterColumn.getSelectedItem(),
                        filterValue);
            }

            ReportQuery query = new ReportQuery(
                    startDate,
                    endDate,
                    filters,
                    (String) sortColumn.getSelectedItem(),
                    ascending.isSelected());

            ReportGenerator generator =
                    reports.get(selectedTitle);

            currentResult = generator.generate(query);

            displayResult(currentResult);

            statusLabel.setText(
                    currentResult.getRows().size()
                            + " row(s) found.");

        } catch (IllegalArgumentException exception) {

            showMessage(exception.getMessage());
        }
    }

    private void displayResult(ReportResult result) {

        String[] columns =
                result.getColumns().toArray(new String[0]);

        DefaultTableModel model =
                new DefaultTableModel(columns, 0) {

                    @Override
                    public boolean isCellEditable(
                            int row,
                            int column) {
                        return false;
                    }
                };

        for (ReportRow row : result.getRows()) {

            model.addRow(new Object[]{
                    row.date() == null ? "" : row.date(),
                    row.category(),
                    row.reference(),
                    row.description(),
                    row.amount(),
                    row.status()
            });
        }

        table.setModel(model);
        table.setAutoCreateRowSorter(true);
    }

    private void exportReport() {

        if (currentResult == null) {
            showMessage("Generate a report before exporting.");
            return;
        }

        JFileChooser chooser =
                new JFileChooser();

        chooser.setDialogTitle("Export Report as CSV");

        chooser.setSelectedFile(
                new java.io.File("careflow-report.csv"));

        if (chooser.showSaveDialog(this)
                != JFileChooser.APPROVE_OPTION) {
            return;
        }

        Path destination =
                chooser.getSelectedFile().toPath();

        try {

            String selectedTitle =
                    (String) reportSelector.getSelectedItem();

            reports.get(selectedTitle)
                    .exportCsv(currentResult, destination);

            statusLabel.setText(
                    "Report exported to " + destination);

        } catch (IOException exception) {

            showMessage(
                    "Could not export the report: "
                            + exception.getMessage());
        }
    }

    private void showMessage(String message) {

        JOptionPane.showMessageDialog(
                this,
                message,
                "Reports",
                JOptionPane.INFORMATION_MESSAGE);
    }
}