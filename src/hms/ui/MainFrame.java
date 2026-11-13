package hms.ui;

import hms.model.User;
import java.awt.*;
import javax.swing.*;

public final class MainFrame extends JFrame {
    private final JPanel content = new JPanel(new CardLayout());

    public MainFrame(User user) {
        super("Hospital Management System");
        User.requireLogin(user);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Ui.TEAL);
        header.setBorder(BorderFactory.createEmptyBorder(16, 24, 16, 24));
        JLabel brand = new JLabel("HMS  /  Hospital Management System");
        brand.setFont(brand.getFont().deriveFont(Font.BOLD, 19f));
        brand.setForeground(Color.WHITE);
        JLabel account = new JLabel(user.username + "  |  " + user.role);
        account.setForeground(Color.WHITE);
        header.add(brand, BorderLayout.WEST);
        header.add(account, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        PatientPanel patients = new PatientPanel(user);
        DoctorPanel doctors = new DoctorPanel(user);
        AppointmentPanel appointments = new AppointmentPanel(user);
        BillingPanel billing = new BillingPanel(user);
        RecordsPanel records = new RecordsPanel(user);
        content.add(patients, "Patients");
        content.add(doctors, "Doctors");
        content.add(appointments, "Appointments");
        content.add(billing, "Billing");
        content.add(records, "View Records");
        add(content, BorderLayout.CENTER);
        JPanel side = new JPanel(new BorderLayout());
        side.setPreferredSize(new Dimension(180, 0));
        side.setBorder(BorderFactory.createEmptyBorder(22, 12, 18, 10));
        JPanel links = new JPanel(new GridLayout(0, 1, 0, 12));
        links.add(Ui.button("Patients", () -> show("Patients", patients::refresh)));
        links.add(Ui.button("Doctors", () -> show("Doctors", doctors::refresh)));
        links.add(Ui.button("Appointments", () -> show("Appointments", appointments::refresh)));
        links.add(Ui.button("Billing", () -> show("Billing", billing::refresh)));
        links.add(Ui.button("View Records", () -> show("View Records", records::refresh)));
        side.add(links, BorderLayout.NORTH);
        side.add(Ui.button("Log out", () -> { dispose(); new LoginFrame().setVisible(true); }), BorderLayout.SOUTH);
        add(side, BorderLayout.WEST);
        setMinimumSize(new Dimension(1060, 700));
        setSize(1240, 800);
        setLocationRelativeTo(null);
        getRootPane().putClientProperty("hms.busy", true);
        SwingUtilities.invokeLater(patients::refresh);
    }

    private void show(String name, Runnable refresh) {
        ((CardLayout) content.getLayout()).show(content, name);
        refresh.run();
    }
}
