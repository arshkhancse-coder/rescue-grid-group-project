package service;
import model.*;
/** Builds the default 20x20 demo city (buildings, traffic, hospitals, units). */
public class CityFactory {
    public static Dispatcher createDefault(int tickMs) {
        Grid g = new Grid(20, 20);
        g.block(4, 3, 6, 8); g.block(10, 10, 12, 15); g.block(14, 2, 17, 5); g.block(3, 14, 7, 17);
        g.setTraffic(0, 9, 8, 9, 4);    // heavy: main avenue
        g.setTraffic(8, 0, 8, 8, 2);    // moderate
        g.setTraffic(13, 6, 13, 18, 2); // moderate
        g.setTraffic(13, 12, 19, 12, 4);// heavy
        Dispatcher d = new Dispatcher(g, tickMs);
        d.addHospital(new Hospital("City Hospital", new Location(1, 1), 1));
        d.addHospital(new Hospital("Central Hospital", new Location(9, 9), 1));
        d.addHospital(new Hospital("North Hospital", new Location(18, 18), 2));
        d.addUnit(new Ambulance("A1", new Location(2, 2)));
        d.addUnit(new Ambulance("A2", new Location(17, 17)));
        d.addUnit(new FireTruck("F1", new Location(0, 10)));
        d.addUnit(new FireTruck("F2", new Location(19, 5)));
        d.addUnit(new PoliceCar("P1", new Location(8, 18)));
        d.addUnit(new PoliceCar("P2", new Location(12, 1)));
        return d;
    }
}
