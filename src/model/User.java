package model;
/** A logged-in dispatcher. ADMIN can edit the map; DISPATCHER can only raise emergencies. */
public class User {
    public enum Role { ADMIN, DISPATCHER }
    private final String name; private final Role role;
    public User(String name, Role role) { this.name = name; this.role = role; }
    public String getName() { return name; }
    public Role getRole() { return role; }
    public boolean isAdmin() { return role == Role.ADMIN; }
}
