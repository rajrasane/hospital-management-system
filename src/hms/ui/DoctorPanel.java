package hms.ui;

import hms.dao.DoctorDAO;
import hms.model.Doctor;
import hms.model.User;
import hms.util.Validation;
import java.awt.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public final class DoctorPanel extends JPanel {
    private final DoctorDAO dao;
    private final JTextField name = Ui.field("doctorName", 24);
    private final JTextField specialization = Ui.field("doctorSpecialization", 24);
    private final JTextField phone = Ui.field("doctorPhone", 20);
    private final JTextField from = Ui.field("doctorFrom", 8);
    private final JTextField until = Ui.field("doctorUntil", 8);
    private final JTextField fee = Ui.field("doctorFee", 10);
    private final JCheckBox available = new JCheckBox("Available for booking", true);
    private final JTextField query = Ui.field("doctorSearch", 24);
    private final JTable table = Ui.table("doctorsTable", "ID", "Name", "Specialization", "Phone", "From", "Until", "Available", "Fee (INR)");
    private List<Doctor> doctors = List.of();
    private int selectedId;

    public DoctorPanel(User user) {
        super(new BorderLayout());
        dao = new DoctorDAO(user);
        JPanel page = Ui.page("Doctor Management", user.isAdmin()
                ? "Daily availability uses 24-hour time. Changes apply to new or updated bookings."
                : "Search and view doctors. Only an admin can add or update doctor information.");
        JPanel center = new JPanel(new BorderLayout(12, 16));
        JPanel form = Ui.form();
        Ui.row(form, 0, "Doctor name *", name);
        Ui.row(form, 1, "Specialization *", specialization);
        Ui.row(form, 2, "Phone *", phone);
        JPanel hours = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        hours.add(from); hours.add(new JLabel("to")); hours.add(until); hours.add(available);
        Ui.row(form, 3, "Daily hours (HH:mm) *", hours);
        Ui.row(form, 4, "Consultation fee (INR) *", fee);
        JButton add = Ui.button("Add doctor", () -> save(false));
        JButton update = Ui.button("Update doctor", () -> save(true));
        add.setEnabled(user.isAdmin()); update.setEnabled(user.isAdmin());
        for (JTextField field : new JTextField[]{name, specialization, phone, from, until, fee}) field.setEditable(user.isAdmin());
        available.setEnabled(user.isAdmin());
        Ui.row(form, 5, "", Ui.buttons(add, update, Ui.button("Clear form", this::clear)));
        center.add(form, BorderLayout.NORTH);
        JPanel list = new JPanel(new BorderLayout(8, 10));
        query.setToolTipText("Search by doctor ID, name or specialization. Leave blank to view all.");
        list.add(Ui.searchBar(query, this::refresh), BorderLayout.NORTH);
        list.add(new JScrollPane(table), BorderLayout.CENTER);
        center.add(list, BorderLayout.CENTER);
        page.add(center, BorderLayout.CENTER); add(page);
        clear();
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting() && table.getSelectedRow() >= 0) {
                Doctor doctor = doctors.get(Ui.selected(table));
                selectedId = doctor.id;
                name.setText(doctor.name); specialization.setText(doctor.specialization); phone.setText(doctor.phone);
                from.setText(doctor.availableFrom.toString()); until.setText(doctor.availableUntil.toString());
                available.setSelected(doctor.available); fee.setText(doctor.fee.toPlainString());
            }
        });
    }

    private void save(boolean update) {
        if (update && selectedId == 0) throw new IllegalArgumentException("Select a doctor to update.");
        if (!update && selectedId != 0) throw new IllegalArgumentException("Use Clear form before adding a new doctor.");
        Doctor doctor = new Doctor(update ? selectedId : 0, name.getText(), specialization.getText(), phone.getText(),
                Validation.time(from.getText()), Validation.time(until.getText()), available.isSelected(), Validation.money(fee.getText()));
        Ui.work(this, () -> dao.save(doctor), id -> {
            clear(); query.setText(""); refresh(); Ui.message(this, "Doctor #" + id + " saved.");
        });
    }

    private void clear() {
        table.clearSelection(); selectedId = 0; name.setText(""); specialization.setText(""); phone.setText("");
        from.setText("09:00"); until.setText("17:00"); fee.setText(""); available.setSelected(true);
    }

    public void refresh() {
        String search = query.getText();
        Ui.work(this, () -> dao.search(search), result -> {
            clear(); DefaultTableModel model = Ui.clear(table); doctors = result;
            for (Doctor d : result) model.addRow(new Object[]{d.id, d.name, d.specialization, d.phone,
                    d.availableFrom, d.availableUntil, d.available ? "Yes" : "No", d.fee});
        });
    }
}
