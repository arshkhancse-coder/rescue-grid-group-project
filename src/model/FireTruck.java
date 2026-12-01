package model;
public class FireTruck extends Unit {
    public FireTruck(String id, Location start) { super(id, start, 1); }
    @Override public EmergencyType getServedType() { return EmergencyType.FIRE; }
    @Override public String getUnitName() { return "Fire Truck"; }
    @Override public int getFuelRate() { return 2; }
}
