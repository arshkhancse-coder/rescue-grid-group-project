package gui;
import exception.AuthenticationException;
import model.User;
import util.UserManager;
import javax.swing.*;
import java.awt.*;
/** Dispatcher login (3 attempts) with optional self-registration. */
public class LoginDialog extends JDialog {
    private static final long serialVersionUID = 1L;
    private final transient UserManager um;
    private transient User result;
    private int attempts = 0;
    private final JTextField userField = new JTextField(14);
    private final JPasswordField passField = new JPasswordField(14);
    private final JLabel msg = new JLabel(" ");

    private LoginDialog(UserManager um) {
        super((Frame) null, "RescueGrid - Dispatcher Login", true);
        this.um = um;
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(BorderFactory.createEmptyBorder(14, 18, 10, 18));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4); c.anchor = GridBagConstraints.WEST;
        JLabel title = new JLabel("RescueGrid Dispatch Centre");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));
        c.gridx = 0; c.gridy = 0; c.gridwidth = 2; p.add(title, c);
        c.gridwidth = 1; c.gridy = 1; p.add(new JLabel("Username:"), c); c.gridx = 1; p.add(userField, c);
        c.gridx = 0; c.gridy = 2; p.add(new JLabel("Password:"), c); c.gridx = 1; p.add(passField, c);
        JButton login = new JButton("Login"), reg = new JButton("Register"), cancel = new JButton("Cancel");
        JPanel b = new JPanel(); b.add(login); b.add(reg); b.add(cancel);
        c.gridx = 0; c.gridy = 3; c.gridwidth = 2; p.add(b, c);
        msg.setForeground(new Color(180, 0, 0)); c.gridy = 4; p.add(msg, c);
        JLabel hint = new JLabel("<html><small>Demo: admin / admin123 (full access)<br>dispatcher / rescue123 (emergencies only)</small></html>");
        c.gridy = 5; p.add(hint, c);
        setContentPane(p);
        login.addActionListener(e -> doLogin());
        reg.addActionListener(e -> doRegister());
        cancel.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(login);
        pack(); setLocationRelativeTo(null); setResizable(false);
    }
    private void doLogin() {
        try { result = um.login(userField.getText(), new String(passField.getPassword())); dispose(); }
        catch (AuthenticationException ex) {
            attempts++; passField.setText("");
            msg.setText(ex.getMessage() + " (attempt " + attempts + "/3)");
            if (attempts >= 3) { JOptionPane.showMessageDialog(this, "Too many failed attempts.", "Access denied", JOptionPane.ERROR_MESSAGE); result = null; dispose(); }
        }
    }
    private void doRegister() {
        try { um.register(userField.getText(), new String(passField.getPassword())); msg.setForeground(new Color(0, 120, 0)); msg.setText("Account created - you can now log in"); }
        catch (AuthenticationException ex) { msg.setForeground(new Color(180, 0, 0)); msg.setText(ex.getMessage()); }
    }
    /** Shows the dialog; returns the user, or null if cancelled / failed. */
    public static User showLogin(UserManager um) { LoginDialog d = new LoginDialog(um); d.setVisible(true); return d.result; }
}
