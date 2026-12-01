package model;
public class Emergency implements Prioritizable, Comparable<Emergency> {
    private static int counter = 0;
    private final int id;
    private final EmergencyType type;
    private final Severity severity;
    private final Location location;
    private final long createdAt;
    private volatile long arrivedAt, resolvedAt;
    private volatile String unitId, hospitalName;
    private volatile boolean resolved, waitLogged;
    private volatile Location access;
    public Emergency(EmergencyType type, Severity severity, Location location) {
        synchronized (Emergency.class) { this.id = ++counter; }
        this.type = type; this.severity = severity; this.location = location; this.createdAt = System.currentTimeMillis();
    }
    public int getId() { return id; }
    public EmergencyType getType() { return type; }
    public Severity getSeverity() { return severity; }
    public Location getLocation() { return location; }
    /** Road cell where vehicles park (differs from getLocation() for incidents inside a building). */
    public Location getAccess() { return access != null ? access : location; }
    public void setAccess(Location a) { access = a; }
    public long getCreatedAt() { return createdAt; }
    public long getArrivedAt() { return arrivedAt; }
    public long getResolvedAt() { return resolvedAt; }
    public String getUnitId() { return unitId; }
    public String getHospitalName() { return hospitalName; }
    public boolean isResolved() { return resolved; }
    public boolean isWaitLogged() { return waitLogged; }
    public void setWaitLogged(boolean b) { waitLogged = b; }
    public void markDispatched(String unitId) { this.unitId = unitId; }
    public void markArrived() { arrivedAt = System.currentTimeMillis(); }
    public void setHospitalName(String n) { hospitalName = n; }
    public void markResolved() { resolvedAt = System.currentTimeMillis(); resolved = true; }
    @Override public int getPriority() { return severity.getLevel(); }
    /** Higher severity first; ties broken by older emergency first. */
    @Override public int compareTo(Emergency o) {
        int c = Integer.compare(o.getPriority(), getPriority());
        return c != 0 ? c : Long.compare(createdAt, o.createdAt);
    }
    @Override public String toString() { return "Emergency#" + id + " " + type + " " + severity + " @" + location; }
}
