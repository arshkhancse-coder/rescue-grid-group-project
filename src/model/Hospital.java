package model;
import exception.HospitalFullException;
public class Hospital {
    private final String name; private final Location location;
    private final int capacity; private int patients;
    public Hospital(String name, Location location, int capacity) { this.name = name; this.location = location; this.capacity = capacity; }
    public String getName() { return name; }
    public Location getLocation() { return location; }
    public synchronized boolean isFull() { return patients >= capacity; }
    public synchronized void admit() throws HospitalFullException {
        if (isFull()) throw new HospitalFullException(name + " is full");
        patients++;
    }
    public synchronized void discharge() { if (patients > 0) patients--; }
    public synchronized int getPatients() { return patients; }
    public int getCapacity() { return capacity; }
}
