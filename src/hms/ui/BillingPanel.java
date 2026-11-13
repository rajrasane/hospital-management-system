package hms.ui;

import hms.dao.AppointmentDAO;
import hms.dao.BillDAO;
import hms.model.Appointment;
import hms.model.Bill;
import hms.model.User;
import hms.util.Validation;
import java.awt.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public final class BillingPanel extends JPanel {
    private final BillDAO dao;
    private final AppointmentDAO appointmentDAO;
    private final JComboBox<Appointment> appointment = new JComboBox<>();
    private final JTextField query = Ui.field("billSearch", 24);
    private final JTable table = Ui.table("billsTable", "Bill ID", "Appointment ID", "Patient", "Doctor", "Amount (INR)", "Issued");
    private List<Bill> bills = List.of();

    public BillingPanel(User user) {
        super(new BorderLayout());
        dao = new BillDAO(user); appointmentDAO = new AppointmentDAO(user);
        appointment.setName("billAppointment");
        JPanel page = Ui.page("Billing & Reports", "Generate one consultation bill per booked appointment. Select a bill to view its details.");
        JPanel center = new JPanel(new BorderLayout(12, 18));
        JPanel form = Ui.form();
        Ui.row(form, 0, "Unbilled appointment", appointment);
        Ui.row(form, 1, "Consultation fee", new JLabel("Uses the doctor's current fee in INR; saved bills keep the issued amount."));
        Ui.row(form, 2, "", Ui.buttons(Ui.button("Generate bill", this::generate), Ui.button("View bill", this::view)));
        center.add(form, BorderLayout.NORTH);
        JPanel list = new JPanel(new BorderLayout(8, 10));
        query.setToolTipText("Search by bill ID, appointment ID, patient or doctor.");
        list.add(Ui.searchBar(query, this::refresh), BorderLayout.NORTH);
        list.add(new JScrollPane(table), BorderLayout.CENTER);
        center.add(list, BorderLayout.CENTER);
        page.add(center, BorderLayout.CENTER); add(page);
    }

    private void generate() {
        Appointment selected = (Appointment) appointment.getSelectedItem();
        if (selected == null) throw new IllegalArgumentException("No unbilled appointment is selected. Book an appointment first.");
        Ui.work(this, () -> dao.generate(selected.id), id -> {
            query.setText(""); refresh(); Ui.message(this, "Bill #" + id + " generated and stored. Select it below to view the bill.");
        });
    }

    private void view() {
        Bill bill = bills.get(Ui.selected(table));
        JTextArea receipt = new JTextArea(bill.receipt(), 15, 44);
        receipt.setEditable(false);
        receipt.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 15));
        receipt.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        JOptionPane.showMessageDialog(this, new JScrollPane(receipt), "Consultation bill #" + bill.id,
                JOptionPane.PLAIN_MESSAGE);
    }

    public void refresh() {
        String search = query.getText();
        Ui.work(this, () -> new Data(appointmentDAO.search(""), dao.search(search)), data -> {
            appointment.removeAllItems();
            for (Appointment a : data.appointments) if ("BOOKED".equals(a.status) && !a.billed) appointment.addItem(a);
            DefaultTableModel model = Ui.clear(table); bills = data.bills;
            for (Bill b : bills) model.addRow(new Object[]{b.id, b.appointmentId, b.patientName, b.doctorName,
                    b.amount, Validation.DATE_TIME.format(b.createdAt)});
        });
    }

    private static final class Data {
        final List<Appointment> appointments;
        final List<Bill> bills;
        Data(List<Appointment> appointments, List<Bill> bills) { this.appointments = appointments; this.bills = bills; }
    }
}
