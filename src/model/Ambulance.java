package model;
public class Ambulance extends Unit {
    public Ambulance(String id, Location start) { super(id, start, 2); }
    @Override public EmergencyType getServedType() { return EmergencyType.MEDICAL; }
    @Override public String getUnitName() { return "Ambulance"; }
    @Override public int getFuelRate() { return 1; }
}
