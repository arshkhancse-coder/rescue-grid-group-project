package service;
import exception.*;
import model.*;
import java.util.*;
/** One thread per mission: drive to scene, work, (medical) deliver to hospital, refuel if low. Also used for refuel-only trips. */
public class MissionWorker implements Runnable {
    public static final int LOW_FUEL = 35;
    private final Dispatcher d; private final Unit unit; private final Emergency e; private final List<Location> route;
    public MissionWorker(Dispatcher d, Unit unit, Emergency e, List<Location> route) { this.d = d; this.unit = unit; this.e = e; this.route = route; }
    /** Refuel-only trip. */
    public MissionWorker(Dispatcher d, Unit unit) { this(d, unit, null, null); }

    @Override public void run() {
        try {
            if (e != null) {
                unit.setRoute(route);
                walk(route, e.getAccess());
                e.markArrived();
                d.log(unit.getUnitName() + " " + unit.getId() + " ARRIVED at Emergency#" + e.getId());
                boolean inside = !e.getAccess().equals(e.getLocation());
                if (inside) { d.log(unit.getId() + " crew exits vehicle and enters the building"); unit.setResponder(e.getAccess()); onFoot(e.getLocation()); }
                sleepTicks(4 + e.getSeverity().getLevel() * 2);
                if (inside) { onFoot(e.getAccess()); unit.setResponder(null); d.log(unit.getId() + " crew back at vehicle"); }
                if (e.getType() == EmergencyType.MEDICAL) transportToHospital();
                e.markResolved();
                unit.addMission();
                d.log("RESOLVED Emergency#" + e.getId() + " by " + unit.getId());
                if (unit.getFuel() < LOW_FUEL) returnToBaseAndRefuel();
            } else {
                returnToBaseAndRefuel();
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } catch (InvalidLocationException ex) {
            d.log("ROUTE ERROR: " + ex.getMessage());
            if (e != null && !e.isResolved()) e.markResolved();
        } finally {
            unit.markFree();
            d.dispatchPending();
        }
    }

    private void returnToBaseAndRefuel() throws InterruptedException {
        unit.setStatus(UnitStatus.REFUELING);
        d.log(unit.getId() + " fuel " + unit.getFuel() + "% - returning to base");
        Location base = unit.getBaseLocation();
        if (!unit.getLocation().equals(base)) {
            try { List<Location> p = d.getGrid().shortestPath(unit.getLocation(), base); unit.setRoute(p); walk(p, base); }
            catch (InvalidLocationException ex) { d.log(unit.getId() + " cannot reach base - refuelling on the spot"); }
        }
        for (int i = 0; i < 10; i++) { sleepTicks(1); unit.addFuel(10); }
        d.log(unit.getId() + " refuelled to " + unit.getFuel() + "%");
    }

    private void transportToHospital() throws InterruptedException {
        for (int attempt = 0; attempt < 40; attempt++) {
            List<Hospital> sorted = new ArrayList<>();
            Map<Hospital, List<Location>> paths = new HashMap<>();
            for (Hospital h : d.getHospitals()) {
                try { paths.put(h, d.getGrid().shortestPath(unit.getLocation(), h.getLocation())); sorted.add(h); }
                catch (InvalidLocationException ex) { /* unreachable */ }
            }
            sorted.sort(Comparator.comparingInt(h -> d.getGrid().pathCost(paths.get(h))));
            for (Hospital h : sorted) {
                try { h.admit(); }
                catch (HospitalFullException ex) { d.log("REROUTE " + h.getName() + " is FULL - " + unit.getId() + " trying next hospital"); continue; }
                d.log(unit.getId() + " transporting patient to " + h.getName());
                e.setHospitalName(h.getName());
                try { walk(paths.get(h), h.getLocation()); }
                catch (InvalidLocationException ex) { h.discharge(); d.log("ROUTE ERROR to " + h.getName() + ": " + ex.getMessage()); continue; }
                sleepTicks(2);
                d.log("Patient admitted at " + h.getName() + " (" + h.getPatients() + "/" + h.getCapacity() + ")");
                scheduleDischarge(h);
                return;
            }
            d.log("All hospitals FULL - " + unit.getId() + " waiting with patient");
            sleepTicks(5);
        }
    }

    private void scheduleDischarge(Hospital h) {
        Thread t = new Thread(() -> {
            try { d.sleep(20L * d.getTickMs()); } catch (InterruptedException ignored) { }
            h.discharge();
            d.log("Bed freed at " + h.getName());
        });
        t.setDaemon(true); t.start();
    }

    /** Walks the path cell by cell; heavy-traffic cells take longer and burn more fuel. Re-plans if a building appears on the route. */
    private void walk(List<Location> initial, Location dest) throws InterruptedException, InvalidLocationException {
        List<Location> path = initial;
        int i = 0;
        while (i < path.size()) {
            Location next = path.get(i);
            if (!d.getGrid().isWalkable(next)) {
                d.log("REROUTE " + unit.getId() + " road blocked at " + next + " - recalculating");
                path = d.getGrid().shortestPath(unit.getLocation(), dest);
                unit.setRoute(path); i = 0; continue;
            }
            int cost = d.getGrid().getCost(next);
            unit.setLocation(next);
            unit.addCell();
            unit.consumeFuel(cost * unit.getFuelRate());
            unit.setRoute(new ArrayList<>(path.subList(i + 1, path.size())));
            long ms = (long) d.getTickMs() * cost / unit.getSpeed();
            if (unit.getFuel() <= 0) ms *= 2; // out of fuel: crawling
            d.sleep(Math.max(ms, 1));
            i++;
        }
    }
    /** Crew member walks one cell at a time (rows first, then columns). */
    private void onFoot(Location to) throws InterruptedException {
        Location p = unit.getResponder();
        while (!p.equals(to)) {
            p = p.getRow() != to.getRow() ? new Location(p.getRow() + Integer.signum(to.getRow() - p.getRow()), p.getCol())
                                          : new Location(p.getRow(), p.getCol() + Integer.signum(to.getCol() - p.getCol()));
            unit.setResponder(p);
            d.sleep(Math.max(d.getTickMs() / 2, 1));
        }
    }
    private void sleepTicks(int n) throws InterruptedException { for (int i = 0; i < n; i++) d.sleep(d.getTickMs()); }
}
