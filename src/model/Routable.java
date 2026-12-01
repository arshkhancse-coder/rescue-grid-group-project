package model;
import java.util.List;
/** Anything that can follow a path on the grid. */
public interface Routable {
    List<Location> getRoute();
    void setRoute(List<Location> route);
}
