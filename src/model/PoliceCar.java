package model;
public class PoliceCar extends Unit {
    public PoliceCar(String id, Location start) { super(id, start, 3); }
    @Override public EmergencyType getServedType() { return EmergencyType.CRIME; }
    @Override public String getUnitName() { return "Police Car"; }
    @Override public int getFuelRate() { return 1; }
}
