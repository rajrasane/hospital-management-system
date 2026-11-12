package hms.ui;

import hms.dao.*;
import hms.model.*;
import hms.util.Validation;
import java.awt.*;
import java.math.BigDecimal;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public final class RecordsPanel extends JPanel {
    private final PatientDAO patientDAO;
    private final AppointmentDAO appointmentDAO;
    private final BillDAO billDAO;
    private final JTextField query = Ui.field("recordsSearch", 24);
    private final JLabel summary = new JLabel(" ");
    private final JTable patients = Ui.table("patientRecords", "ID", "Name", "Age", "Gender", "Phone", "Address");
    private final JTable appointments = Ui.table("appointmentRecords", "ID", "Patient", "Doctor", "Date / time", "Status", "Billed", "Reason");
    private final JTable bills = Ui.table("billingRecords", "Bill ID", "Appointment ID", "Patient", "Doctor", "Amount (INR)", "Issued");

    public RecordsPanel(User user) {
        super(new BorderLayout());
        patientDAO = new PatientDAO(user); appointmentDAO = new AppointmentDAO(user); billDAO = new BillDAO(user);
        JPanel page = Ui.page("View Records", "Basic patient, appointment and billing reports. Search by patient name, or leave blank for all records.");
        JPanel center = new JPanel(new BorderLayout(8, 14));
        center.add(Ui.searchBar(query, this::refresh), BorderLayout.NORTH);
        JTabbedPane tabs = new JTabbedPane();
        tabs.setName("recordTabs");
        tabs.addTab("Patients", new JScrollPane(patients));
        tabs.addTab("Appointments", new JScrollPane(appointments));
        tabs.addTab("Bills", new JScrollPane(bills));
        center.add(tabs, BorderLayout.CENTER);
        center.add(summary, BorderLayout.SOUTH);
        page.add(center, BorderLayout.CENTER); add(page);
    }

    public void refresh() {
        String search = query.getText();
        Ui.work(this, () -> new Data(patientDAO.search(search), appointmentDAO.search(search), billDAO.search(search)), data -> {
            DefaultTableModel pm = Ui.clear(patients), am = Ui.clear(appointments), bm = Ui.clear(bills);
            for (Patient p : data.patients) pm.addRow(new Object[]{p.id, p.name, p.age, p.gender, p.phone, p.address});
            for (Appointment a : data.appointments) am.addRow(new Object[]{a.id, a.patientName, a.doctorName,
                    Validation.DATE_TIME.format(a.time), a.status, a.billed ? "Yes" : "No", a.reason});
            BigDecimal total = BigDecimal.ZERO;
            for (Bill b : data.bills) {
                bm.addRow(new Object[]{b.id, b.appointmentId, b.patientName, b.doctorName, b.amount, Validation.DATE_TIME.format(b.createdAt)});
                total = total.add(b.amount);
            }
            summary.setText("Displayed records: " + data.patients.size() + " patients   |   " + data.appointments.size()
                    + " appointments   |   " + data.bills.size() + " bills   |   Billed total: INR " + total.setScale(2).toPlainString());
        });
    }

    private static final class Data {
        final List<Patient> patients;
        final List<Appointment> appointments;
        final List<Bill> bills;
        Data(List<Patient> patients, List<Appointment> appointments, List<Bill> bills) {
            this.patients = patients; this.appointments = appointments; this.bills = bills;
        }
    }
}
