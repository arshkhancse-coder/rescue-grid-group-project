package util;
import model.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
/** File handling: event log (append) and save/load of emergencies (CSV). */
public class FileManager {
    public static final String LOG_FILE = "data/log.txt";
    public static final String EMERGENCY_FILE = "data/emergencies.csv";
    private static void ensureParent(String path) throws IOException {
        Path p = Paths.get(path).getParent();
        if (p != null) Files.createDirectories(p);
    }
    public static synchronized void appendLog(String line) throws IOException {
        ensureParent(LOG_FILE);
        try (PrintWriter w = new PrintWriter(new FileWriter(LOG_FILE, true))) { w.println(line); }
    }
    /** Writes rows as CSV, quoting fields that contain commas. */
    public static void writeCsv(String path, List<String[]> rows) throws IOException {
        ensureParent(path);
        try (PrintWriter w = new PrintWriter(new FileWriter(path))) {
            for (String[] r : rows) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < r.length; i++) { if (i > 0) sb.append(','); sb.append(r[i].contains(",") ? "\"" + r[i] + "\"" : r[i]); }
                w.println(sb);
            }
        }
    }
    public static void saveEmergencies(List<Emergency> list, String path) throws IOException {
        ensureParent(path);
        try (PrintWriter w = new PrintWriter(new FileWriter(path))) {
            w.println("type,severity,row,col");
            for (Emergency e : list)
                w.println(e.getType() + "," + e.getSeverity() + "," + e.getLocation().getRow() + "," + e.getLocation().getCol());
        }
    }
    public static List<Emergency> loadEmergencies(String path) throws IOException {
        List<Emergency> out = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new FileReader(path))) {
            String line = r.readLine(); // header
            int n = 1;
            while ((line = r.readLine()) != null) {
                n++;
                if (line.trim().isEmpty()) continue;
                try {
                    String[] p = line.split(",");
                    out.add(new Emergency(EmergencyType.valueOf(p[0].trim()), Severity.valueOf(p[1].trim()),
                            new Location(Integer.parseInt(p[2].trim()), Integer.parseInt(p[3].trim()))));
                } catch (RuntimeException ex) { throw new IOException("Corrupt data on line " + n + ": " + line); }
            }
        }
        return out;
    }
}
