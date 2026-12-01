package service;
import model.*;
import java.text.SimpleDateFormat;
import java.util.*;
/** Builds table rows (first row = header) for the history and per-unit statistics. */
public class Statistics {
    private static String secs(long ms) { return String.format(Locale.US, "%.1f", ms / 1000.0); }
    public static List<String[]> historyRows(Dispatcher d) {
        SimpleDateFormat f = new SimpleDateFormat("HH:mm:ss");
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"ID", "Type", "Severity", "Location", "Created", "Unit", "Hospital", "Status", "Response (s)", "Total (s)"});
        for (Emergency e : d.getAllEmergencies()) {
            String status = e.isResolved() ? "RESOLVED" : e.getUnitId() == null ? "QUEUED" : e.getArrivedAt() == 0 ? "EN ROUTE" : "IN PROGRESS";
            rows.add(new String[]{String.valueOf(e.getId()), e.getType().toString(), e.getSeverity().toString(), e.getLocation().toString(),
                f.format(new Date(e.getCreatedAt())), e.getUnitId() == null ? "-" : e.getUnitId(), e.getHospitalName() == null ? "-" : e.getHospitalName(), status,
                e.getArrivedAt() == 0 ? "-" : secs(e.getArrivedAt() - e.getCreatedAt()),
                e.isResolved() ? secs(e.getResolvedAt() - e.getCreatedAt()) : "-"});
        }
        return rows;
    }
    public static double avgResponse(List<Emergency> list) {
        long sum = 0; int n = 0;
        for (Emergency e : list) if (e.getArrivedAt() > 0) { sum += e.getArrivedAt() - e.getCreatedAt(); n++; }
        return n == 0 ? -1 : sum / 1000.0 / n;
    }
    public static List<String[]> unitRows(Dispatcher d) {
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"Unit", "Type", "Missions", "Avg response (s)", "Cells travelled", "Fuel (%)", "Status"});
        for (Unit u : d.getUnits()) {
            List<Emergency> mine = new ArrayList<>();
            for (Emergency e : d.getAllEmergencies()) if (u.getId().equals(e.getUnitId())) mine.add(e);
            double avg = avgResponse(mine);
            rows.add(new String[]{u.getId(), u.getUnitName(), String.valueOf(u.getMissions()), avg < 0 ? "-" : String.format(Locale.US, "%.1f", avg),
                String.valueOf(u.getCellsTravelled()), String.valueOf(u.getFuel()), u.getStatus().toString()});
        }
        return rows;
    }
    public static String summary(Dispatcher d) {
        int total = d.getAllEmergencies().size(), resolved = 0;
        for (Emergency e : d.getAllEmergencies()) if (e.isResolved()) resolved++;
        double avg = avgResponse(d.getAllEmergencies());
        return "Total: " + total + "   Resolved: " + resolved + "   Active/queued: " + (total - resolved) + "   Avg response: " + (avg < 0 ? "-" : String.format(Locale.US, "%.1f s", avg));
    }
}
