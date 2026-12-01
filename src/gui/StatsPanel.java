package gui;
import service.*;
import util.FileManager;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.List;
/** Summary + incident history table + per-unit statistics table, with CSV export. */
public class StatsPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    public static final String HISTORY_CSV = "data/history.csv", UNITS_CSV = "data/unit_stats.csv";
    private final transient Dispatcher d;
    private final JLabel summary = new JLabel(" ");
    private final DefaultTableModel historyModel = new DefaultTableModel(), unitModel = new DefaultTableModel();
    private final JPanel chart = new Chart();
    private transient List<String[]> lastHistory = new ArrayList<>(), lastUnits = new ArrayList<>();
    public StatsPanel(Dispatcher d) {
        super(new BorderLayout(6, 6));
        this.d = d;
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        summary.setFont(summary.getFont().deriveFont(Font.BOLD, 13f));
        add(summary, BorderLayout.NORTH);
        JTable ht = new JTable(historyModel), ut = new JTable(unitModel);
        ht.setAutoCreateRowSorter(true); ut.setAutoCreateRowSorter(true);
        ht.setFillsViewportHeight(true); ut.setFillsViewportHeight(true);
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Incident History", new JScrollPane(ht));
        tabs.addTab("Unit Statistics", new JScrollPane(ut));
        tabs.addTab("Response Chart", chart);
        add(tabs, BorderLayout.CENTER);
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton export = new JButton("Export CSV");
        export.addActionListener(e -> export());
        south.add(export);
        add(south, BorderLayout.SOUTH);
        setPreferredSize(new Dimension(760, 400));
        refresh();
    }
    public void refresh() {
        summary.setText(Statistics.summary(d));
        List<String[]> h = Statistics.historyRows(d), u = Statistics.unitRows(d);
        if (!same(h, lastHistory)) { fill(historyModel, h); lastHistory = h; }
        if (!same(u, lastUnits)) { fill(unitModel, u); lastUnits = u; }
        chart.repaint();
    }
    private static boolean same(List<String[]> a, List<String[]> b) {
        if (a.size() != b.size()) return false;
        for (int i = 0; i < a.size(); i++) if (!Arrays.equals(a.get(i), b.get(i))) return false;
        return true;
    }
    private static void fill(DefaultTableModel m, List<String[]> rows) {
        Object[][] data = new Object[rows.size() - 1][];
        for (int i = 1; i < rows.size(); i++) data[i - 1] = rows.get(i);
        m.setDataVector(data, rows.get(0));
    }
    private void export() {
        try {
            FileManager.writeCsv(HISTORY_CSV, Statistics.historyRows(d));
            FileManager.writeCsv(UNITS_CSV, Statistics.unitRows(d));
            JOptionPane.showMessageDialog(this, "Saved:\n" + new File(HISTORY_CSV).getAbsolutePath() + "\n" + new File(UNITS_CSV).getAbsolutePath());
        } catch (IOException ex) { JOptionPane.showMessageDialog(this, "Export failed: " + ex.getMessage(), "File error", JOptionPane.ERROR_MESSAGE); }
    }

    /** Bar chart: average response time (seconds) per unit, coloured by unit type. */
    private class Chart extends JPanel {
        private static final long serialVersionUID = 1L;
        private double val(String[] r) { try { return Double.parseDouble(r[3]); } catch (NumberFormatException e) { return 0; } }
        @Override protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0;
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int n = lastUnits.size() - 1;
            if (n <= 0) return;
            double max = 1;
            for (int i = 1; i <= n; i++) max = Math.max(max, val(lastUnits.get(i)));
            int bw = (getWidth() - 80) / n, base = getHeight() - 40;
            g.setColor(new Color(220, 225, 235));
            g.drawString("Average response time per unit (seconds)", 20, 20);
            g.drawLine(40, base, getWidth() - 20, base);
            for (int i = 1; i <= n; i++) {
                String[] r = lastUnits.get(i);
                int bh = (int) ((base - 50) * val(r) / max), x = 50 + (i - 1) * bw;
                g.setColor(r[1].startsWith("Amb") ? new Color(46, 160, 100) : r[1].startsWith("Fire") ? new Color(205, 50, 50) : new Color(60, 100, 200));
                g.fillRoundRect(x, base - bh, bw - 14, bh, 6, 6);
                g.setColor(new Color(220, 225, 235));
                g.drawString(r[0], x + (bw - 14) / 2 - 8, base + 16);
                g.drawString(r[3], x + (bw - 14) / 2 - 8, base - bh - 4);
            }
        }
    }
}
