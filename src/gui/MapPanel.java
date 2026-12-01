package gui;
import model.*;
import service.*;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.List;
import java.util.function.Consumer;
/** Draws the city: roads, traffic, buildings, hospitals, emergencies, units (with fuel bars) and routes. */
public class MapPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    public static final int CELL = 30;
    private final transient Dispatcher d;
    private transient Consumer<Location> clickListener;
    private final java.util.Map<Unit, double[]> pos = new java.util.HashMap<>(), rpos = new java.util.HashMap<>();
    public MapPanel(Dispatcher d) {
        this.d = d;
        setPreferredSize(new Dimension(d.getGrid().getCols() * CELL, d.getGrid().getRows() * CELL));
        addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent ev) {
                if (clickListener != null) clickListener.accept(new Location(ev.getY() / CELL, ev.getX() / CELL));
            }
        });
    }
    public void setClickListener(Consumer<Location> l) { clickListener = l; }
    static Color typeColor(EmergencyType t) {
        switch (t) { case FIRE: return new Color(255, 140, 0); case MEDICAL: return new Color(220, 20, 60); default: return new Color(65, 105, 225); }
    }
    static Color unitColor(Unit u) {
        if (u instanceof Ambulance) return new Color(46, 139, 87);
        if (u instanceof FireTruck) return new Color(178, 34, 34);
        return new Color(25, 25, 112);
    }
    @Override protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Grid grid = d.getGrid();
        for (int r = 0; r < grid.getRows(); r++) for (int c = 0; c < grid.getCols(); c++) {
            int x = c * CELL, y = r * CELL;
            if (grid.isBlocked(r, c)) { drawBuilding(g, grid, r, c, x, y); continue; }
            else {
                int cost = grid.getCost(r, c);
                g.setColor(cost >= 4 ? new Color(150, 60, 60) : cost >= 2 ? new Color(140, 110, 40) : new Color(34, 40, 54));
                g.fillRect(x, y, CELL, CELL);
            }
            g.setColor(new Color(48, 56, 74)); g.drawRect(x, y, CELL, CELL);
        }
        for (Hospital h : d.getHospitals()) {
            int x = h.getLocation().getCol() * CELL, y = h.getLocation().getRow() * CELL;
            g.setColor(Color.WHITE); g.fillRect(x + 2, y + 2, CELL - 4, CELL - 4);
            g.setColor(new Color(200, 0, 0)); g.drawRect(x + 2, y + 2, CELL - 4, CELL - 4);
            g.fillRect(x + 12, y + 6, 6, 18); g.fillRect(x + 6, y + 12, 18, 6);
            g.setFont(new Font("SansSerif", Font.BOLD, 10));
            g.setColor(h.isFull() ? Color.RED : new Color(0, 110, 0));
            g.drawString(h.getPatients() + "/" + h.getCapacity(), x + 3, y + CELL - 3 + (y + CELL + 10 > getHeight() ? -CELL + 12 : 9));
        }
        for (Unit u : d.getUnits()) {
            List<Location> route = u.getRoute();
            if (route == null || route.isEmpty()) continue;
            Color c = unitColor(u);
            g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 140));
            g.setStroke(new BasicStroke(3f));
            Location prev = u.getLocation();
            for (Location l : route) {
                g.drawLine(prev.getCol() * CELL + CELL / 2, prev.getRow() * CELL + CELL / 2, l.getCol() * CELL + CELL / 2, l.getRow() * CELL + CELL / 2);
                prev = l;
            }
        }
        g.setStroke(new BasicStroke(1f));
        for (Emergency e : d.getAllEmergencies()) {
            int x = e.getLocation().getCol() * CELL, y = e.getLocation().getRow() * CELL;
            if (e.isResolved()) { // green tick that rises and fades out
                long age = System.currentTimeMillis() - e.getResolvedAt(); int up = (int) (age / 50);
                if (age < 1500) {
                    int al = (int) (255 * (1 - age / 1500.0));
                    g.setColor(new Color(40, 200, 90, al)); g.fillOval(x + 3, y + 3 - up, CELL - 6, CELL - 6);
                    g.setColor(new Color(255, 255, 255, al)); g.setStroke(new BasicStroke(3f));
                    g.drawLine(x + 9, y + 15 - up, x + 14, y + 20 - up); g.drawLine(x + 14, y + 20 - up, x + 22, y + 10 - up); g.setStroke(new BasicStroke(1f));
                }
                continue;
            }
            Color tc = typeColor(e.getType());
            double ph = (System.currentTimeMillis() % 1200) / 1200.0; int rr = (int) (ph * 12); // pulsing ring
            g.setColor(new Color(tc.getRed(), tc.getGreen(), tc.getBlue(), (int) (170 * (1 - ph)))); g.setStroke(new BasicStroke(2f));
            g.drawOval(x + 3 - rr, y + 3 - rr, CELL - 6 + 2 * rr, CELL - 6 + 2 * rr); g.setStroke(new BasicStroke(1f));
            if (grid.isBlocked(e.getLocation())) { drawIncident(g, e, x, y); continue; } // incident inside a building
            g.setColor(tc); g.fillOval(x + 3, y + 3, CELL - 6, CELL - 6);
            g.setColor(Color.WHITE); g.drawOval(x + 3, y + 3, CELL - 6, CELL - 6);
            g.setFont(new Font("SansSerif", Font.BOLD, 13));
            g.drawString(String.valueOf(e.getSeverity().getLevel()), x + 11, y + 20);
        }
        for (Emergency e : d.getAllEmergencies()) if (!e.isResolved() && e.getType() == EmergencyType.FIRE && e.getArrivedAt() > 0) drawWater(g, e);
        for (Unit u : d.getUnits()) {
            Location l = u.getLocation();
            double[] pp = pos.computeIfAbsent(u, k -> new double[]{l.getCol() * CELL, l.getRow() * CELL});
            pp[0] += (l.getCol() * CELL - pp[0]) * 0.2; pp[1] += (l.getRow() * CELL - pp[1]) * 0.2; // ease toward target
            int x = (int) pp[0], y = (int) pp[1];
            Color c = unitColor(u);
            drawVehicle(g, u, x, y);
            drawResponder(g, u);
            int fuel = u.getFuel(), w = (CELL - 10) * fuel / Unit.MAX_FUEL;
            g.setColor(new Color(60, 60, 60)); g.fillRect(x + 5, y + CELL - 5, CELL - 10, 3);
            g.setColor(fuel > 50 ? new Color(60, 200, 90) : fuel > 25 ? Color.ORANGE : Color.RED);
            g.fillRect(x + 5, y + CELL - 5, w, 3);
        }
    }

    /** Draws a small vehicle icon with Java2D shapes (no image files needed). */
    private void drawVehicle(Graphics2D g, Unit u, int x, int y) {
        boolean amb = u instanceof Ambulance, fire = u instanceof FireTruck;
        g.setColor(amb ? new Color(245, 245, 245) : fire ? new Color(205, 35, 35) : new Color(30, 50, 120));
        g.fillRoundRect(x + 3, y + 11, 24, 10, 5, 5);                                   // body
        g.setColor(new Color(150, 215, 255)); g.fillRect(x + 19, y + 12, 6, 4);          // windshield
        if (amb) { g.setColor(new Color(215, 30, 50)); g.fillRect(x + 9, y + 13, 6, 2); g.fillRect(x + 11, y + 11, 2, 6); } // red cross
        else if (fire) { g.setColor(Color.WHITE); g.drawLine(x + 5, y + 14, x + 17, y + 14); for (int i = 6; i < 17; i += 3) g.drawLine(x + i, y + 12, x + i, y + 16); } // ladder
        else { g.setColor(Color.WHITE); g.fillRect(x + 9, y + 15, 9, 3); }               // police door stripe
        g.setColor(Color.BLACK); g.fillOval(x + 6, y + 19, 5, 5); g.fillOval(x + 19, y + 19, 5, 5); // wheels
        boolean flash = !u.isAvailable() && (System.currentTimeMillis() / 250) % 2 == 0;  // siren flashes on a call
        g.setColor(flash ? Color.RED : u.isAvailable() ? Color.GRAY : Color.BLUE); g.fillRect(x + 20, y + 8, 6, 3);
        if (u.getStatus() == UnitStatus.REFUELING) { g.setColor(new Color(255, 200, 0)); g.drawRoundRect(x + 2, y + 10, 25, 11, 5, 5); }
        g.setFont(new Font("SansSerif", Font.BOLD, 9)); g.setColor(Color.WHITE); g.drawString(u.getId(), x + 3, y + 9);
    }

    private static boolean bld(Grid g, int r, int c) { return r >= 0 && c >= 0 && r < g.getRows() && c < g.getCols() && g.isBlocked(r, c); }
    /** Building tile: wall, roof edge, lit/unlit windows, ground-floor door. */
    private void drawBuilding(Graphics2D g, Grid grid, int r, int c, int x, int y) {
        int tone = (r * 31 + c * 17) % 3 * 8;
        g.setColor(new Color(88 + tone, 98 + tone, 124)); g.fillRect(x, y, CELL, CELL);
        if (!bld(grid, r - 1, c)) { g.setColor(new Color(150, 70, 60)); g.fillRect(x, y, CELL, 5); }
        for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) {
            g.setColor((r * 7 + c * 13 + i * 3 + j) % 3 != 0 ? new Color(255, 225, 130) : new Color(35, 45, 65));
            g.fillRect(x + 5 + i * 13, y + 7 + j * 7, 8, 5);
        }
        if (!bld(grid, r + 1, c) && c % 3 == 1) { g.setColor(new Color(110, 70, 40)); g.fillRect(x + 11, y + 21, 8, 9); }
        if (!bld(grid, r, c - 1)) { g.setColor(new Color(60, 66, 86)); g.fillRect(x, y, 1, CELL); }
    }
    /** What an incident inside a building looks like: flames / danger sign / injured-person badge. */
    private void drawIncident(Graphics2D g, Emergency e, int x, int y) {
        long t = System.currentTimeMillis();
        switch (e.getType()) {
            case FIRE:
                g.setColor(new Color(255, 60, 0, 90)); g.fillRect(x, y, CELL, CELL);
                for (int i = 0; i < 3; i++) {
                    int h = (int) ((12 + 6 * Math.sin(t / 120.0 + i * 2)) * (e.getArrivedAt() > 0 ? 0.55 : 1)), fx = x + 4 + i * 9; // flames weaken under water
                    g.setColor(new Color(255, 110, 0)); g.fillPolygon(new int[]{fx, fx + 4, fx + 8}, new int[]{y + 27, y + 27 - h, y + 27}, 3);
                    g.setColor(Color.YELLOW); g.fillPolygon(new int[]{fx + 2, fx + 4, fx + 6}, new int[]{y + 27, y + 27 - h / 2, y + 27}, 3);
                }
                break;
            case CRIME:
                g.setColor((t / 300) % 2 == 0 ? new Color(255, 200, 0) : new Color(220, 30, 30));
                g.fillPolygon(new int[]{x + 15, x + 2, x + 28}, new int[]{y + 3, y + 27, y + 27}, 3);
                g.setColor(Color.BLACK); g.setFont(new Font("SansSerif", Font.BOLD, 16)); g.drawString("!", x + 12, y + 25);
                break;
            default:
                g.setColor(Color.WHITE); g.fillOval(x + 3, y + 3, 24, 24);
                g.setColor(new Color(220, 20, 60)); g.fillRect(x + 12, y + 7, 6, 16); g.fillRect(x + 7, y + 12, 16, 6);
        }
        g.setFont(new Font("SansSerif", Font.BOLD, 10)); g.setColor(Color.WHITE); g.drawString("" + e.getSeverity().getLevel(), x + 22, y + 28);
    }
    /** Crew member on foot (hidden while inside the building), eased like the vehicles. */
    private void drawResponder(Graphics2D g, Unit u) {
        Location rl = u.getResponder(); Emergency e = u.getAssigned();
        if (rl == null || e == null || rl.equals(e.getLocation())) { rpos.remove(u); return; }
        double[] p = rpos.computeIfAbsent(u, k -> new double[]{rl.getCol() * CELL, rl.getRow() * CELL});
        p[0] += (rl.getCol() * CELL - p[0]) * 0.25; p[1] += (rl.getRow() * CELL - p[1]) * 0.25;
        int x = (int) p[0], y = (int) p[1];
        Color uni = u instanceof Ambulance ? new Color(30, 170, 110) : u instanceof FireTruck ? new Color(240, 160, 20) : new Color(30, 50, 130);
        g.setColor(new Color(0, 0, 0, 80)); g.fillOval(x + 9, y + 24, 12, 4);
        g.setColor(uni); g.fillRoundRect(x + 10, y + 11, 10, 12, 4, 4);                        // uniform
        g.setColor(Color.BLACK); g.fillRect(x + 11, y + 23, 3, 4); g.fillRect(x + 16, y + 23, 3, 4);
        g.setColor(new Color(240, 200, 160)); g.fillOval(x + 11, y + 4, 8, 8);                  // head
        g.setColor(u instanceof FireTruck ? new Color(200, 30, 30) : u instanceof PoliceCar ? uni : Color.WHITE); g.fillArc(x + 10, y + 2, 10, 8, 0, 180); // helmet / cap
    }
    /** Water jet from the fire truck to the fire: arcing droplets plus a splash. */
    private void drawWater(Graphics2D g, Emergency e) {
        for (Unit u : d.getUnits()) if (u.getId().equals(e.getUnitId())) {
            double x0 = u.getLocation().getCol() * CELL + CELL * 0.8, y0 = u.getLocation().getRow() * CELL + 10;
            double x1 = e.getLocation().getCol() * CELL + CELL / 2.0, y1 = e.getLocation().getRow() * CELL + CELL / 2.0;
            long t = System.currentTimeMillis();
            g.setColor(new Color(120, 200, 255, 230));
            for (int i = 0; i < 10; i++) {
                double f = (t / 500.0 + i / 10.0) % 1;
                g.fillOval((int) (x0 + (x1 - x0) * f) - 2, (int) (y0 + (y1 - y0) * f - 14 * Math.sin(Math.PI * f)) - 2, 5, 5);
            }
            g.setColor(new Color(180, 230, 255, 210));
            for (int i = 0; i < 6; i++) { double a = t / 90.0 + i * 1.05; g.fillOval((int) (x1 + 10 * Math.cos(a)) - 2, (int) (y1 + 8 * Math.sin(a)) - 2, 4, 4); } // splash
        }
    }
}
