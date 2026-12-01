package gui;
import service.Dispatcher;
import javax.swing.*;
import java.awt.Frame;
/** Non-modal statistics window that refreshes twice a second while open. */
public class StatsDialog extends JDialog {
    private static final long serialVersionUID = 1L;
    public StatsDialog(Frame owner, Dispatcher d) {
        super(owner, "Statistics & Incident History", false);
        StatsPanel panel = new StatsPanel(d);
        setContentPane(panel);
        javax.swing.Timer t = new javax.swing.Timer(500, e -> { if (isVisible()) panel.refresh(); });
        t.start();
        pack(); setLocationRelativeTo(owner);
    }
}
