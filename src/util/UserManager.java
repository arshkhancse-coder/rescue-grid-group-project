package util;
import exception.AuthenticationException;
import model.User;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
/** File-based dispatcher accounts: data/users.csv (username,SHA-256 hash,role). */
public class UserManager {
    public static final String FILE = "data/users.csv";
    public UserManager() throws IOException {
        Path p = Paths.get(FILE);
        if (!Files.exists(p)) {
            Files.createDirectories(p.getParent());
            Files.write(p, Arrays.asList("username,passwordHash,role",
                "admin," + hash("admin123") + ",ADMIN", "dispatcher," + hash("rescue123") + ",DISPATCHER"));
        }
    }
    static String hash(String s) {
        try {
            byte[] b = MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte x : b) sb.append(String.format("%02x", x));
            return sb.toString();
        } catch (java.security.NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
    public User login(String name, String password) throws AuthenticationException {
        if (name == null || name.trim().isEmpty() || password == null || password.isEmpty())
            throw new AuthenticationException("Enter both username and password");
        try {
            List<String> lines = Files.readAllLines(Paths.get(FILE));
            for (int i = 1; i < lines.size(); i++) {
                String[] p = lines.get(i).split(",");
                if (p.length == 3 && p[0].equalsIgnoreCase(name.trim()) && p[1].equals(hash(password)))
                    return new User(p[0], User.Role.valueOf(p[2]));
            }
        } catch (IOException e) { throw new AuthenticationException("Cannot read user file: " + e.getMessage()); }
        throw new AuthenticationException("Invalid username or password");
    }
    public void register(String name, String password) throws AuthenticationException {
        name = name == null ? "" : name.trim();
        if (!name.matches("[A-Za-z0-9_]{3,15}")) throw new AuthenticationException("Username: 3-15 letters, digits or _");
        if (password == null || password.length() < 6) throw new AuthenticationException("Password must be at least 6 characters");
        try {
            for (String l : Files.readAllLines(Paths.get(FILE)))
                if (l.split(",")[0].equalsIgnoreCase(name)) throw new AuthenticationException("Username already exists");
            Files.write(Paths.get(FILE), Collections.singletonList(name + "," + hash(password) + ",DISPATCHER"), StandardOpenOption.APPEND);
        } catch (IOException e) { throw new AuthenticationException("Cannot write user file: " + e.getMessage()); }
    }
}
