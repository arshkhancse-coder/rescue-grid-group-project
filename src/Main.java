import gui.LoginDialog;
import gui.MainFrame;
import model.User;
import util.UserManager;
import javax.swing.*;
import java.io.IOException;
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try { // dark Nimbus theme
                UIManager.put("control", new java.awt.Color(38, 44, 58)); UIManager.put("nimbusBase", new java.awt.Color(52, 62, 86));
                UIManager.put("text", new java.awt.Color(230, 232, 240)); UIManager.put("nimbusLightBackground", new java.awt.Color(28, 33, 44));
                UIManager.put("info", new java.awt.Color(50, 56, 70)); UIManager.put("nimbusSelectionBackground", new java.awt.Color(40, 120, 200));
                UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
            } catch (Exception ignored) { }
            UserManager um;
            try { um = new UserManager(); }
            catch (IOException e) { JOptionPane.showMessageDialog(null, "Cannot create user file: " + e.getMessage(), "Startup error", JOptionPane.ERROR_MESSAGE); return; }
            User u = LoginDialog.showLogin(um);
            if (u == null) { System.exit(0); return; }
            new MainFrame(u).setVisible(true);
        });
    }
}
