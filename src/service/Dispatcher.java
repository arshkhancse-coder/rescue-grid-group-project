package service;
import exception.*;
import model.*;
import util.FileManager;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
/** Central control: priority queue, fastest-unit selection (traffic + fuel aware), map editing, one worker thread per mission. */
public class Dispatcher {
    public static final int FUEL_RESERVE = 15;
    private final Grid grid;
    private volatile int tickMs;
    private volatile boolean paused;
    private final List<Unit> units = new CopyOnWriteArrayList<>();
    private final List<Hospital> hospitals = new CopyOnWriteArrayList<>();
    private final List<Emergency> pending = new ArrayList<>();
    private final List<Emergency> all = new CopyOnWriteArrayList<>();
    private volatile Consumer<String> logListener;

    public Dispatcher(Grid grid, int tickMs) { this.grid = grid; this.tickMs = tickMs; }
    public Grid getGrid() { return grid; }
    public int getTickMs() { return tickMs; }
    public void setTickMs(int ms) { tickMs = ms; }
    public void setPaused(boolean p) { paused = p; }
    public boolean isPaused() { return paused; }
    /** Sleep that freezes while the simulation is paused (all workers use this). */
    public void sleep(long ms) throws InterruptedException {
        for (long left = ms; left > 0; ) {
            if (paused) { Thread.sleep(50); continue; }
            long s = Math.min(left, 20); Thread.sleep(s); left -= s;
        }
    }
    public List<Unit> getUnits() { return units; }
    public List<Hospital> getHospitals() { return hospitals; }
    public List<Emergency> getAllEmergencies() { return all; }
    public void addUnit(Unit u) { units.add(u); }
    public void addHospital(Hospital h) { hospitals.add(h); }
    public void setLogListener(Consumer<String> l) { logListener = l; }

    public void log(String msg) {
        String line = "[" + new SimpleDateFormat("HH:mm:ss").format(new Date()) + "] " + msg;
        try { FileManager.appendLog(line); } catch (java.io.IOException ex) { System.err.println("Log write failed: " + ex.getMessage()); }
        Consumer<String> l = logListener;
        if (l != null) l.accept(line);
    }
    public synchronized int pendingCount() { return pending.size(); }

    public synchronized void addEmergency(Emergency e) throws InvalidLocationException {
        e.setAccess(accessPoint(e.getLocation()));
        all.add(e); pending.add(e);
        log("NEW " + e + (e.getAccess().equals(e.getLocation()) ? "" : " - inside building, vehicle parks at " + e.getAccess()));
        dispatchPending();
    }

    /** Highest severity first; each gets the fastest unit (route cost / speed) that has enough fuel. */
    public synchronized void dispatchPending() {
        Collections.sort(pending);
        Iterator<Emergency> it = pending.iterator();
        while (it.hasNext()) {
            Emergency e = it.next();
            Unit best = null; List<Location> bestPath = null; double bestEta = Double.MAX_VALUE; int bestCost = 0;
            List<Unit> lowFuel = new ArrayList<>();
            for (Unit u : units) {
                if (!u.isAvailable() || !u.canHandle(e)) continue;
                try {
                    List<Location> p = grid.shortestPath(u.getLocation(), e.getAccess());
                    int cost = grid.pathCost(p);
                    if (u.getFuel() < cost * u.getFuelRate() + FUEL_RESERVE) { lowFuel.add(u); continue; }
                    double eta = (double) cost / u.getSpeed();
                    if (eta < bestEta) { best = u; bestPath = p; bestEta = eta; bestCost = cost; }
                } catch (InvalidLocationException ex) { /* unreachable, skip */ }
            }
            if (best == null) {
                for (Unit u : lowFuel) if (u.getFuel() < Unit.MAX_FUEL && u.beginRefuel()) {
                    log("FUEL " + u.getId() + " has " + u.getFuel() + "% - too low for Emergency#" + e.getId() + ", going to refuel");
                    startWorker(new MissionWorker(this, u), u);
                }
                if (!e.isWaitLogged()) { e.setWaitLogged(true); log("WAITING Emergency#" + e.getId() + " - no free " + e.getType() + " unit" + (lowFuel.isEmpty() ? "" : " (low-fuel units refuelling)")); }
                continue;
            }
            try { best.dispatchTo(e); } catch (NoUnitAvailableException ex) { continue; }
            it.remove();
            e.markDispatched(best.getId());
            log("DISPATCH " + best.getUnitName() + " " + best.getId() + " -> Emergency#" + e.getId() + " (" + bestPath.size() + " cells, road cost " + bestCost + ", fuel " + best.getFuel() + "%)");
            startWorker(new MissionWorker(this, best, e, bestPath), best);
        }
    }
    /** Incident inside a building: vehicles go to the nearest road cell. */
    private Location accessPoint(Location l) throws InvalidLocationException {
        requireInside(l);
        if (grid.isWalkable(l)) return l;
        Location best = null;
        for (int r = 0; r < grid.getRows(); r++) for (int c = 0; c < grid.getCols(); c++) {
            Location k = new Location(r, c);
            if (grid.isWalkable(k) && (best == null || k.distanceTo(l) < best.distanceTo(l))) best = k;
        }
        if (best == null) throw new InvalidLocationException("No road access to " + l);
        return best;
    }
    private void startWorker(MissionWorker w, Unit u) { Thread t = new Thread(w, "mission-" + u.getId()); t.setDaemon(true); t.start(); }

    // ---------------- map editing (admin) ----------------
    private boolean occupied(Location l) {
        for (Hospital h : hospitals) if (h.getLocation().equals(l)) return true;
        for (Unit u : units) if (u.getLocation().equals(l)) return true;
        for (Emergency e : all) if (!e.isResolved() && e.getLocation().equals(l)) return true;
        return false;
    }
    private void requireInside(Location l) throws InvalidLocationException {
        if (!grid.inBounds(l)) throw new InvalidLocationException("Location " + l + " is outside the map");
    }
    public synchronized void addBuilding(Location l) throws InvalidLocationException {
        requireInside(l);
        if (grid.isBlocked(l)) throw new InvalidLocationException("There is already a building at " + l);
        if (occupied(l)) throw new InvalidLocationException("Cell " + l + " is occupied by a unit, hospital or active emergency");
        grid.setBlocked(l, true);
    }
    public synchronized void removeBuilding(Location l) throws InvalidLocationException {
        requireInside(l);
        if (!grid.isBlocked(l)) throw new InvalidLocationException("There is no building at " + l);
        grid.setBlocked(l, false);
    }
    public synchronized void cycleTraffic(Location l) throws InvalidLocationException {
        requireInside(l);
        if (grid.isBlocked(l)) throw new InvalidLocationException("Traffic can only be set on roads, not buildings");
        grid.cycleTraffic(l);
    }
    public synchronized Hospital placeHospital(Location l, int capacity) throws InvalidLocationException {
        if (!grid.isWalkable(l)) throw new InvalidLocationException("Hospital must be placed on a road cell");
        if (occupied(l)) throw new InvalidLocationException("Cell " + l + " is occupied");
        Hospital h = new Hospital("Hospital " + (hospitals.size() + 1), l, capacity);
        hospitals.add(h);
        return h;
    }
    public synchronized void removeHospital(Location l) throws InvalidLocationException {
        for (Hospital h : hospitals) if (h.getLocation().equals(l)) {
            if (h.getPatients() > 0) throw new InvalidLocationException(h.getName() + " still has patients and cannot be removed");
            hospitals.remove(h); return;
        }
        throw new InvalidLocationException("No hospital at " + l);
    }
    public synchronized Unit placeUnit(EmergencyType type, Location l) throws InvalidLocationException {
        if (!grid.isWalkable(l)) throw new InvalidLocationException("Unit must be placed on a road cell");
        if (occupied(l)) throw new InvalidLocationException("Cell " + l + " is occupied");
        Unit u;
        switch (type) {
            case MEDICAL: u = new Ambulance(nextId("A"), l); break;
            case FIRE: u = new FireTruck(nextId("F"), l); break;
            default: u = new PoliceCar(nextId("P"), l);
        }
        units.add(u);
        log("STATION " + u.getUnitName() + " " + u.getId() + " added at " + l);
        dispatchPending();
        return u;
    }
    public synchronized void removeUnit(Location l) throws InvalidLocationException, NoUnitAvailableException {
        for (Unit u : units) if (u.getLocation().equals(l)) {
            if (!u.isAvailable()) throw new NoUnitAvailableException(u.getId() + " is busy and cannot be removed");
            units.remove(u); log("STATION " + u.getId() + " removed"); return;
        }
        throw new InvalidLocationException("No unit at " + l);
    }
    private String nextId(String prefix) {
        int max = 0;
        for (Unit u : units) if (u.getId().startsWith(prefix)) try { max = Math.max(max, Integer.parseInt(u.getId().substring(1))); } catch (NumberFormatException ignored) { }
        return prefix + (max + 1);
    }
}
