package gui;
import exception.*;
import model.*;
import service.*;
import util.FileManager;
import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.util.Random;

public class MainFrame extends JFrame {
    private static final long serialVersionUID = 1L;
    private static final String[] ADMIN_ACTIONS = {"Add Emergency", "Toggle Traffic", "Add Building", "Remove Building",
        "Add Hospital", "Remove Hospital", "Add Ambulance", "Add Fire Truck", "Add Police Car", "Remove Unit"};
    private final transient Dispatcher d = CityFactory.createDefault(300);
    private final transient User user;
    private final MapPanel map = new MapPanel(d);
    private final JComboBox<String> actionBox;
    private final JComboBox<EmergencyType> typeBox = new JComboBox<>(EmergencyType.values());
    private final JComboBox<Severity> sevBox = new JComboBox<>(Severity.values());
    private final JSpinner capSpinner = new JSpinner(new SpinnerNumberModel(2, 1, 10, 1));
    private final JTextArea logArea = new JTextArea(11, 38);
    private final JTextArea statusArea = new JTextArea(10, 38);
    private final transient Random rnd = new Random();
    private final JLabel dash = new JLabel(" ");
    private StatsDialog statsDialog;

    public MainFrame(User user) {
        super("RescueGrid - Smart Emergency Dispatch System   |   " + user.getName() + " (" + user.getRole() + ")");
        this.user = user;
        actionBox = new JComboBox<>(user.isAdmin() ? ADMIN_ACTIONS : new String[]{ADMIN_ACTIONS[0]});
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout(8, 8));
        add(buildTopBar(), BorderLayout.NORTH);
        add(map, BorderLayout.CENTER);
        add(buildSidePanel(), BorderLayout.EAST);
        map.setClickListener(this::onMapClick);
        d.setLogListener(line -> SwingUtilities.invokeLater(() -> { logArea.append(line + "\n"); logArea.setCaretPosition(logArea.getDocument().getLength()); }));
        d.log("LOGIN " + user.getName() + " (" + user.getRole() + ")");
        int[] n = {0};
        new javax.swing.Timer(30, ev -> { map.repaint(); if (++n[0] % 8 == 0) refreshStatus(); }).start(); // ~33 fps animation
        pack(); setLocationRelativeTo(null);
    }

    private <T extends JComponent> T left(T c) { c.setAlignmentX(Component.LEFT_ALIGNMENT); return c; }
    private JPanel row(Component... cs) {
        JPanel r = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 2));
        for (Component c : cs) r.add(c);
        return left(r);
    }
    private JButton button(String t, java.awt.event.ActionListener a) { JButton b = new JButton(t); b.addActionListener(a); return b; }

    /** Live dashboard (left) + pause button and speed slider (right). */
    private JPanel buildTopBar() {
        JPanel bar = new JPanel(new BorderLayout(10, 0));
        bar.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        dash.setFont(dash.getFont().deriveFont(Font.BOLD, 14f));
        JToggleButton pause = new JToggleButton("Pause");
        pause.addActionListener(ev -> { d.setPaused(pause.isSelected()); pause.setText(pause.isSelected() ? "Resume" : "Pause"); });
        JSlider speed = new JSlider(50, 400, 100);
        JLabel sl = new JLabel("Speed 1.0x");
        speed.addChangeListener(ev -> { d.setTickMs(30000 / speed.getValue()); sl.setText(String.format("Speed %.1fx", speed.getValue() / 100.0)); });
        JPanel right = new JPanel(); right.add(sl); right.add(speed); right.add(pause);
        bar.add(dash, BorderLayout.WEST); bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private JPanel buildSidePanel() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createEmptyBorder(8, 4, 8, 8));
        p.add(left(new JLabel("Map click action (then click a cell on the map):")));
        p.add(row(actionBox));
        p.add(row(new JLabel("Type:"), typeBox, new JLabel("Severity:"), sevBox, new JLabel("Hospital beds:"), capSpinner));
        p.add(row(button("Random Emergency", ev -> addRandom()), button("Load Demo", ev -> loadDemo())));
        p.add(row(button("Save Emergencies", ev -> save()), button("Load Emergencies", ev -> load()), button("Statistics", ev -> showStats())));
        p.add(left(new JLabel("<html><small>Emergency: red=medical orange=fire blue=crime (number = severity)<br>"
            + "Traffic: yellow=moderate (x2 cost)  red=heavy (x4 cost). Bar under unit = fuel.<br>Click a BUILDING to report an incident inside it.</small></html>")));
        statusArea.setEditable(false); statusArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        p.add(Box.createVerticalStrut(4)); p.add(left(new JLabel("Units / Hospitals:"))); p.add(left(new JScrollPane(statusArea)));
        logArea.setEditable(false); logArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        p.add(Box.createVerticalStrut(4)); p.add(left(new JLabel("Event log (saved to data/log.txt):"))); p.add(left(new JScrollPane(logArea)));
        return p;
    }

    private void onMapClick(Location l) {
        String act = (String) actionBox.getSelectedItem();
        try {
            switch (act) {
                case "Add Emergency": d.addEmergency(new Emergency((EmergencyType) typeBox.getSelectedItem(), (Severity) sevBox.getSelectedItem(), l)); return;
                case "Toggle Traffic": d.cycleTraffic(l); break;
                case "Add Building": d.addBuilding(l); break;
                case "Remove Building": d.removeBuilding(l); break;
                case "Add Hospital": d.placeHospital(l, (Integer) capSpinner.getValue()); break;
                case "Remove Hospital": d.removeHospital(l); break;
                case "Add Ambulance": d.placeUnit(EmergencyType.MEDICAL, l); break;
                case "Add Fire Truck": d.placeUnit(EmergencyType.FIRE, l); break;
                case "Add Police Car": d.placeUnit(EmergencyType.CRIME, l); break;
                case "Remove Unit": d.removeUnit(l); break;
                default: return;
            }
            d.log("MAP EDIT by " + user.getName() + ": " + act + " at " + l);
        } catch (InvalidLocationException | NoUnitAvailableException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Action not allowed", JOptionPane.ERROR_MESSAGE);
        }
    }
    private void add(Emergency e) {
        try { d.addEmergency(e); }
        catch (InvalidLocationException ex) { JOptionPane.showMessageDialog(this, ex.getMessage(), "Invalid location", JOptionPane.ERROR_MESSAGE); }
    }
    private void addRandom() {
        Location l = new Location(rnd.nextInt(d.getGrid().getRows()), rnd.nextInt(d.getGrid().getCols())); // road or building
        add(new Emergency(EmergencyType.values()[rnd.nextInt(3)], Severity.values()[rnd.nextInt(4)], l));
    }
    private void loadDemo() {
        add(new Emergency(EmergencyType.MEDICAL, Severity.CRITICAL, new Location(8, 2)));
        add(new Emergency(EmergencyType.MEDICAL, Severity.HIGH, new Location(3, 10)));
        add(new Emergency(EmergencyType.FIRE, Severity.HIGH, new Location(5, 5)));   // building on fire
        add(new Emergency(EmergencyType.CRIME, Severity.MEDIUM, new Location(11, 12))); // crime in building
        add(new Emergency(EmergencyType.MEDICAL, Severity.MEDIUM, new Location(15, 3))); // injured inside building
        add(new Emergency(EmergencyType.FIRE, Severity.LOW, new Location(18, 1)));
    }
    private void save() {
        try { FileManager.saveEmergencies(d.getAllEmergencies(), FileManager.EMERGENCY_FILE);
              JOptionPane.showMessageDialog(this, "Saved to " + FileManager.EMERGENCY_FILE); }
        catch (IOException ex) { JOptionPane.showMessageDialog(this, "Save failed: " + ex.getMessage(), "File error", JOptionPane.ERROR_MESSAGE); }
    }
    private void load() {
        try { for (Emergency e : FileManager.loadEmergencies(FileManager.EMERGENCY_FILE)) add(e); }
        catch (IOException ex) { JOptionPane.showMessageDialog(this, "Load failed: " + ex.getMessage(), "File error", JOptionPane.ERROR_MESSAGE); }
    }
    private void showStats() {
        if (statsDialog == null) statsDialog = new StatsDialog(this, d);
        statsDialog.setVisible(true); statsDialog.toFront();
    }
    private void refreshStatus() {
        StringBuilder sb = new StringBuilder();
        for (Unit u : d.getUnits()) sb.append(String.format("%-11s %-3s %-9s fuel %3d%% %s%n", u.getUnitName(), u.getId(), u.getStatus(), u.getFuel(), u.getLocation()));
        for (Hospital h : d.getHospitals()) sb.append(String.format("%-17s beds %d/%d%n", h.getName(), h.getPatients(), h.getCapacity()));
        sb.append("Queued emergencies: ").append(d.pendingCount());
        statusArea.setText(sb.toString());
        int res = 0, act = 0;
        for (Emergency e : d.getAllEmergencies()) if (e.isResolved()) res++; else if (e.getUnitId() != null) act++;
        long free = d.getUnits().stream().filter(Unit::isAvailable).count();
        double avg = Statistics.avgResponse(d.getAllEmergencies());
        dash.setText("ACTIVE " + act + "    QUEUED " + d.pendingCount() + "    RESOLVED " + res + "    AVG RESPONSE "
            + (avg < 0 ? "-" : String.format("%.1fs", avg)) + "    FREE UNITS " + free + "/" + d.getUnits().size());
    }
}
