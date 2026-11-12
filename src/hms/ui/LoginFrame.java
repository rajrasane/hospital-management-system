package hms.ui;

import hms.dao.UserDAO;
import java.awt.*;
import java.util.Arrays;
import javax.swing.*;

public final class LoginFrame extends JFrame {
    private final JTextField username = Ui.field("username", 22);
    private final JPasswordField password = new JPasswordField(22);
    private final JButton login;

    public LoginFrame() {
        super("Hospital Management System - Login");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        password.setName("password");
        JPanel page = Ui.page("Hospital Management System", "MCA Semester 1  |  Sign in to your workspace");
        JPanel form = Ui.form();
        Ui.row(form, 0, "Username", username);
        Ui.row(form, 1, "Password", password);
        login = Ui.button("Sign in", this::login);
        Ui.row(form, 2, "", login);
        page.add(form, BorderLayout.CENTER);
        page.add(new JLabel("Authorized access for admins and receptionists"), BorderLayout.SOUTH);
        setContentPane(page);
        getRootPane().setDefaultButton(login);
        setSize(590, 340);
        setResizable(false);
        setLocationRelativeTo(null);
    }

    private void login() {
        if (!login.isEnabled()) return;
        String name = username.getText();
        char[] secret = password.getPassword();
        login.setEnabled(false);
        password.setText("");
        Ui.work(this, () -> {
            try { return new UserDAO().login(name, secret); }
            finally { Arrays.fill(secret, '\0'); SwingUtilities.invokeLater(() -> login.setEnabled(true)); }
        }, user -> {
            if (user == null) { Ui.message(this, "Incorrect username or password, or inactive account."); return; }
            new MainFrame(user).setVisible(true);
            dispose();
        });
    }
}
