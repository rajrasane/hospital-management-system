package hms;

import hms.ui.LoginFrame;
import hms.ui.Ui;
import javax.swing.SwingUtilities;

public final class Main {
    private Main() { }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Ui.theme();
            new LoginFrame().setVisible(true);
        });
    }
}
