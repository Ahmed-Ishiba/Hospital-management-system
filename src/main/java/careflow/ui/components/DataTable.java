package careflow.ui.components;

// Creates a styled sortable table for displaying application records.

import careflow.ui.theme.Theme;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;

public class DataTable extends JPanel {

    private final DefaultTableModel model;
    private final JTable table;

    public DataTable(String[] columns) {
        setLayout(new BorderLayout());
        setBackground(Theme.SURFACE);

        model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        table = new JTable(model);
        table.setFont(Theme.BODY_FONT);
        table.setRowHeight(30);
        table.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION
        );
        table.setFillsViewportHeight(true);
        table.setAutoCreateRowSorter(true);

        table.getTableHeader().setFont(
                new Font("SansSerif", Font.BOLD, 12)
        );

        table.getTableHeader().setBackground(
                new Color(238, 242, 246)
        );

        table.setGridColor(Theme.BORDER);

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(
                BorderFactory.createLineBorder(Theme.BORDER)
        );

        add(scrollPane, BorderLayout.CENTER);
    }

    public void addRow(Object... values) {
        model.addRow(values);
    }

    public void clearRows() {
        model.setRowCount(0);
    }

    public int getSelectedModelRow() {
        int selected = table.getSelectedRow();

        if (selected < 0) {
            return -1;
        }

        return table.convertRowIndexToModel(selected);
    }

    public Object getValueAt(int row, int column) {
        return model.getValueAt(row, column);
    }

    public JTable getTable() {
        return table;
    }

    public DefaultTableModel getModel() {
        return model;
    }

    public void setRowSorter(TableRowSorter<DefaultTableModel> sorter) {
        table.setRowSorter(sorter);
    }
}