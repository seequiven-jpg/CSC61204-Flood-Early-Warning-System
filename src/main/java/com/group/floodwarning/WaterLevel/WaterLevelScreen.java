package com.group.floodwarning.WaterLevel;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;

/** Standalone desktop screen for station water levels. */
public final class WaterLevelScreen {
    // Define the screen colors and table cell spacing.
    private static final Color SIDEBAR_BLUE = new Color(0x8ED0EB);
    private static final Color PAGE_GRAY = new Color(0xF2F2F2);
    private static final Color HEADER_GRAY = new Color(0xE7E7E7);
    private static final Color BORDER_GRAY = new Color(0xD8DEE1);
    private static final Color TEXT_COLOR = new Color(0x242C33);
    private static final Border CELL_PADDING = BorderFactory.createEmptyBorder(0, 14, 0, 14);

    private WaterLevelScreen() {}

    public static void main(String[] args) {
        // Create the window on the Swing event thread.
        SwingUtilities.invokeLater(() -> show(FloodReportGenerator.live()));
    }

    static void show(FloodReportGenerator reportGenerator) {
        JFrame window = new JFrame("Flood water levels");
        window.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        window.setContentPane(createContent(reportGenerator));
        window.pack();
        window.setLocationRelativeTo(null);
        window.setVisible(true);
    }

    public static JPanel createContent() {
        return createContent(FloodReportGenerator.live());
    }

    static JPanel createContent(FloodReportGenerator reportGenerator) {
        // Create a read-only table for station readings and their danger status.
        String[] columns = {"Station", "Water level", "Danger threshold", "Danger status"};
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        model.addRow(new String[]{"", "Loading…", "Loading…", "Loading…"});

        // Put the sidebar and reading table in one window.
        JPanel content = new JPanel(new BorderLayout());
        content.add(createSidebar(), BorderLayout.WEST);
        content.add(createReadingPanel(model), BorderLayout.CENTER);

        loadReadings(reportGenerator, model);
        return content;
    }

    // Build the blue panel with the screen title.
    private static JPanel createSidebar() {
        JLabel title = new JLabel("<html>Flood water<br>levels</html>");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 25f));
        title.setForeground(TEXT_COLOR);

        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(SIDEBAR_BLUE);
        sidebar.setPreferredSize(new Dimension(224, 0));
        sidebar.setBorder(BorderFactory.createEmptyBorder(48, 30, 30, 20));
        sidebar.add(title, BorderLayout.NORTH);
        return sidebar;
    }

    // Place the table in a scrollable area.
    private static JPanel createReadingPanel(DefaultTableModel model) {
        JTable table = createTable(model);
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createLineBorder(BORDER_GRAY));
        scrollPane.getViewport().setBackground(Color.WHITE);

        JPanel readingPanel = new JPanel(new BorderLayout());
        readingPanel.setBackground(PAGE_GRAY);
        readingPanel.setBorder(BorderFactory.createEmptyBorder(48, 36, 48, 36));
        readingPanel.add(scrollPane, BorderLayout.CENTER);
        return readingPanel;
    }

    private static JTable createTable(DefaultTableModel model) {
        JTable table = new JTable(model);
        Font tableFont = table.getFont().deriveFont(Font.PLAIN, 15f);
        table.setFont(tableFont);
        table.setBackground(Color.WHITE);
        table.setForeground(TEXT_COLOR);
        table.setGridColor(BORDER_GRAY);
        table.setRowHeight(36);
        table.setShowVerticalLines(false);
        table.setFillsViewportHeight(true);
        table.setPreferredScrollableViewportSize(new Dimension(830, 360));

        int[] columnWidths = {365, 140, 175, 150};
        for (int index = 0; index < columnWidths.length; index++) {
            int alignment = index == 0 ? SwingConstants.LEADING : SwingConstants.TRAILING;
            var column = table.getColumnModel().getColumn(index);
            column.setPreferredWidth(columnWidths[index]);
            column.setCellRenderer(cellRenderer(alignment));
            column.setHeaderRenderer(headerRenderer(alignment, tableFont));
        }

        var header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(830, 38));
        return table;
    }

    private static DefaultTableCellRenderer cellRenderer(int alignment) {
        var renderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                           boolean focused, int row, int column) {
                super.getTableCellRendererComponent(table, value, selected, focused, row, column);
                setBorder(BorderFactory.createCompoundBorder(getBorder(), CELL_PADDING));
                return this;
            }
        };
        renderer.setHorizontalAlignment(alignment);
        return renderer;
    }

    private static TableCellRenderer headerRenderer(int alignment, Font font) {
        JLabel label = new JLabel("", alignment);
        label.setOpaque(true);
        label.setBackground(HEADER_GRAY);
        label.setForeground(TEXT_COLOR);
        label.setFont(font.deriveFont(Font.BOLD));
        label.setBorder(CELL_PADDING);
        return (table, value, selected, focused, row, column) -> {
            label.setText(value.toString());
            return label;
        };
    }

    // Translate the existing classification into a danger status for the table.
    private static String dangerStatus(String category) {
        return switch (category) {
            case "DANGEROUS" -> "Dangerous";
            case "LOW", "MED", "HIGH" -> "Not dangerous";
            default -> "Unavailable";
        };
    }

    private static void loadReadings(FloodReportGenerator reportGenerator, DefaultTableModel model) {
        new SwingWorker<List<FloodReportGenerator.StationReading>, Void>() {
            @Override
            protected List<FloodReportGenerator.StationReading> doInBackground() {
                return reportGenerator.readings();
            }

            @Override
            protected void done() {
                // Clear the loading row before displaying results.
                model.setRowCount(0);
                try {
                    for (var reading : get()) {
                        var status = reading.status();
                        model.addRow(new String[]{reading.location(), status.waterLevel(),
                                status.dangerThreshold(), dangerStatus(status.category())});
                    }
                } catch (InterruptedException failure) {
                    Thread.currentThread().interrupt();
                    model.addRow(new String[]{"", "UNAVAILABLE", "UNAVAILABLE", "Unavailable"});
                } catch (ExecutionException failure) {
                    model.addRow(new String[]{"", "UNAVAILABLE", "UNAVAILABLE", "Unavailable"});
                }
            }
        }.execute();
    }
}
