package hms.ui;

import java.awt.*;
import java.sql.SQLException;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/** A few shared Swing helpers keep the forms readable. */
public final class Ui {
    public static final Color TEAL = new Color(16, 108, 105);
    public static final Color INK = new Color(30, 50, 63);
    public static final Color BACKGROUND = new Color(242, 246, 248);

    private Ui() { }

    public static void theme() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) UIManager.setLookAndFeel(info.getClassName());
            }
        } catch (ReflectiveOperationException | UnsupportedLookAndFeelException ignored) { }
        UIManager.put("defaultFont", new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        UIManager.put("nimbusBase", TEAL);
        UIManager.put("nimbusSelectionBackground", TEAL);
        UIManager.put("control", BACKGROUND);
    }

    public static JPanel page(String title, String subtitle) {
        JPanel panel = new JPanel(new BorderLayout(12, 16));
        panel.setBorder(BorderFactory.createEmptyBorder(22, 24, 22, 24));
        JPanel heading = new JPanel(new GridLayout(0, 1, 0, 6));
        JLabel label = new JLabel(title);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 25f));
        label.setForeground(INK);
        heading.add(label);
        heading.add(new JLabel(subtitle));
        panel.add(heading, BorderLayout.NORTH);
        return panel;
    }

    public static JTextField field(String name, int columns) {
        JTextField field = new JTextField(columns);
        field.setName(name);
        return field;
    }

    public static JPanel form() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(218, 228, 232)),
                BorderFactory.createEmptyBorder(14, 14, 14, 14)));
        return panel;
    }

    public static void row(JPanel form, int row, String label, JComponent field) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row;
        c.gridx = 0;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(5, 3, 5, 12);
        JLabel text = new JLabel(label);
        text.setLabelFor(field);
        form.add(text, c);
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        form.add(field, c);
    }

    public static JButton button(String text, Runnable action) {
        JButton button = new JButton(text);
        button.setName(text);
        button.addActionListener(event -> {
            JRootPane root = SwingUtilities.getRootPane(button);
            if (root == null || !Boolean.TRUE.equals(root.getClientProperty("hms.busy"))) guard(button, action);
        });
        return button;
    }

    public static JPanel buttons(JButton... buttons) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        for (JButton button : buttons) panel.add(button);
        return panel;
    }

    public static JTable table(String name, String... columns) {
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        JTable table = new JTable(model);
        table.setName(name);
        table.setRowHeight(32);
        table.setAutoCreateRowSorter(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.getTableHeader().setReorderingAllowed(false);
        return table;
    }

    public static DefaultTableModel clear(JTable table) {
        table.clearSelection();
        // Also reset the keyboard selection anchor before the sorted rows change.
        table.getSelectionModel().setAnchorSelectionIndex(-1);
        table.getSelectionModel().setLeadSelectionIndex(-1);
        DefaultTableModel model = (DefaultTableModel) table.getModel();
        model.setRowCount(0);
        return model;
    }

    public static int selected(JTable table) {
        int row = table.getSelectedRow();
        if (row < 0) throw new IllegalArgumentException("Select a row first.");
        return table.convertRowIndexToModel(row);
    }

    public static JPanel searchBar(JTextField query, Runnable search) {
        JPanel bar = new JPanel(new BorderLayout(8, 0));
        bar.add(query, BorderLayout.CENTER);
        bar.add(button("Search / Refresh", search), BorderLayout.EAST);
        query.addActionListener(event -> {
            JRootPane root = SwingUtilities.getRootPane(query);
            if (root == null || !Boolean.TRUE.equals(root.getClientProperty("hms.busy"))) guard(query, search);
        });
        return bar;
    }

    public static void guard(Component owner, Runnable action) {
        try { action.run(); } catch (IllegalArgumentException ex) { error(owner, ex); }
    }

    public static void message(Component owner, String message) {
        JOptionPane.showMessageDialog(owner, message, "Hospital Management System", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void error(Component owner, Throwable error) {
        String message = error.getMessage();
        if (error instanceof SQLException) {
            SQLException sql = (SQLException) error;
            if (sql.getErrorCode() == 1062) message = "This record already exists. Refresh the list before trying again.";
            else if (sql.getErrorCode() == 1452) message = "A related record is missing. Refresh the list and select it again.";
            else message = "Database operation failed. Check MySQL, the JDBC driver and config/database.properties.\n"
                    + "Technical detail: " + sql.getMessage();
        }
        JOptionPane.showMessageDialog(owner, message, "Please check", JOptionPane.ERROR_MESSAGE);
    }

    @FunctionalInterface public interface Task<T> { T run() throws Exception; }

    /** JDBC runs off the Swing event thread; screen updates run on that thread. */
    public static <T> void work(Component owner, Task<T> task, Consumer<T> success) {
        JRootPane root = SwingUtilities.getRootPane(owner);
        Component glass = root == null ? null : root.getGlassPane();
        if (glass != null) {
            root.putClientProperty("hms.busy", true);
            if (glass.getMouseListeners().length == 0) glass.addMouseListener(new java.awt.event.MouseAdapter() { });
            glass.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
            glass.setVisible(true);
        }
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception { return task.run(); }
            @Override protected void done() {
                if (glass != null) { glass.setVisible(false); root.putClientProperty("hms.busy", false); }
                try { success.accept(get()); }
                catch (InterruptedException ex) { Thread.currentThread().interrupt(); error(owner, ex); }
                catch (ExecutionException ex) { error(owner, ex.getCause()); }
                catch (RuntimeException ex) { error(owner, ex); }
            }
        }.execute();
    }
}
