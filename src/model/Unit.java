package model;
import exception.NoUnitAvailableException;
import java.util.ArrayList;
import java.util.List;
public abstract class Unit implements Dispatchable, Routable {
    public static final int MAX_FUEL = 100;
    protected final String id;
    protected final Location base;
    protected Location location;
    protected UnitStatus status = UnitStatus.AVAILABLE;
    protected int speed; // cells per tick on a normal road
    protected volatile List<Location> route = new ArrayList<>();
    protected Emergency assigned;
    private int fuel = MAX_FUEL, missions, cellsTravelled;
    private volatile Location responder; // crew member on foot (null = in vehicle)
    protected Unit(String id, Location start, int speed) { this.id = id; this.base = start; this.location = start; this.speed = speed; }
    public abstract EmergencyType getServedType();
    public abstract String getUnitName();
    /** Fuel burned per unit of road cost (traffic burns more fuel). */
    public abstract int getFuelRate();
    public String getId() { return id; }
    public Location getBaseLocation() { return base; }
    public synchronized Location getLocation() { return location; }
    public synchronized void setLocation(Location l) { location = l; }
    public synchronized UnitStatus getStatus() { return status; }
    public synchronized void setStatus(UnitStatus s) { status = s; }
    public int getSpeed() { return speed; }
    public Location getResponder() { return responder; }
    public void setResponder(Location l) { responder = l; }
    public Emergency getAssigned() { return assigned; }
    public synchronized int getFuel() { return fuel; }
    public synchronized void consumeFuel(int a) { fuel = Math.max(0, fuel - a); }
    public synchronized void addFuel(int a) { fuel = Math.min(MAX_FUEL, fuel + a); }
    public synchronized boolean beginRefuel() { if (status != UnitStatus.AVAILABLE) return false; status = UnitStatus.REFUELING; return true; }
    public synchronized void addMission() { missions++; }
    public synchronized int getMissions() { return missions; }
    public synchronized void addCell() { cellsTravelled++; }
    public synchronized int getCellsTravelled() { return cellsTravelled; }
    @Override public synchronized boolean isAvailable() { return status == UnitStatus.AVAILABLE; }
    @Override public boolean canHandle(Emergency e) { return e.getType() == getServedType(); }
    @Override public synchronized void dispatchTo(Emergency e) throws NoUnitAvailableException {
        if (!isAvailable()) throw new NoUnitAvailableException(id + " is not available");
        assigned = e; status = UnitStatus.EN_ROUTE;
    }
    @Override public synchronized void markFree() { assigned = null; responder = null; status = UnitStatus.AVAILABLE; route = new ArrayList<>(); }
    @Override public List<Location> getRoute() { return route; }
    @Override public void setRoute(List<Location> r) { route = r; }
    @Override public String toString() { return getUnitName() + " " + id + " " + status + " @" + location; }
}
