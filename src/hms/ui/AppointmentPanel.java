package hms.ui;

import hms.dao.AppointmentDAO;
import hms.dao.DoctorDAO;
import hms.dao.PatientDAO;
import hms.model.*;
import hms.util.Validation;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public final class AppointmentPanel extends JPanel {
    private final AppointmentDAO dao;
    private final PatientDAO patientDAO;
    private final DoctorDAO doctorDAO;
    private final JComboBox<Patient> patient = new JComboBox<>();
    private final JComboBox<Doctor> doctor = new JComboBox<>();
    private final JTextField time = Ui.field("appointmentTime", 24);
    private final JTextField reason = Ui.field("appointmentReason", 24);
    private final JTextField query = Ui.field("appointmentSearch", 24);
    private final JTable table = Ui.table("appointmentsTable", "ID", "Patient", "Doctor", "Date / time", "Status", "Billed", "Reason");
    private final JLabel selection = new JLabel("New appointment");
    private List<Appointment> appointments = List.of();
    private int selectedId;

    public AppointmentPanel(User user) {
        super(new BorderLayout());
        dao = new AppointmentDAO(user); patientDAO = new PatientDAO(user); doctorDAO = new DoctorDAO(user);
        patient.setName("appointmentPatient"); doctor.setName("appointmentDoctor");
        JPanel page = Ui.page("Appointment Management", "Book a 30-minute slot. Cancelled slots become available for booking again.");
        JPanel center = new JPanel(new BorderLayout(12, 16));
        JPanel form = Ui.form();
        Ui.row(form, 0, "Patient *", patient);
        Ui.row(form, 1, "Doctor *", doctor);
        Ui.row(form, 2, "Date / time *", time);
        time.setToolTipText("yyyy-MM-dd HH:mm; choose :00 or :30 within the doctor's daily hours.");
        Ui.row(form, 3, "Format", new JLabel("yyyy-MM-dd HH:mm  |  24-hour time, on the hour or half-hour"));
        Ui.row(form, 4, "Reason", reason);
        Ui.row(form, 5, "", Ui.buttons(Ui.button("Book appointment", () -> save(false)),
                Ui.button("Update appointment", () -> save(true)), Ui.button("Cancel appointment", this::cancel),
                Ui.button("Clear form", this::clear)));
        Ui.row(form, 6, "Editing", selection);
        center.add(form, BorderLayout.NORTH);
        JPanel list = new JPanel(new BorderLayout(8, 10));
        query.setToolTipText("Search by appointment ID, patient, doctor or date (yyyy-MM-dd).");
        list.add(Ui.searchBar(query, this::refresh), BorderLayout.NORTH);
        list.add(new JScrollPane(table), BorderLayout.CENTER);
        center.add(list, BorderLayout.CENTER);
        page.add(center, BorderLayout.CENTER); add(page); clear();
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting() && table.getSelectedRow() >= 0) {
                Appointment a = appointments.get(Ui.selected(table));
                selectedId = a.id;
                for (int i = 0; i < patient.getItemCount(); i++) if (patient.getItemAt(i).id == a.patientId) patient.setSelectedIndex(i);
                for (int i = 0; i < doctor.getItemCount(); i++) if (doctor.getItemAt(i).id == a.doctorId) doctor.setSelectedIndex(i);
                time.setText(Validation.DATE_TIME.format(a.time)); reason.setText(a.reason);
                selection.setText("Appointment #" + a.id + " / " + a.status + (a.billed ? " / billed (read only)" : ""));
            }
        });
    }

    private void save(boolean update) {
        if (update && selectedId == 0) throw new IllegalArgumentException("Select an appointment to update.");
        if (!update && selectedId != 0) throw new IllegalArgumentException("Use Clear form before booking a new appointment.");
        Patient p = (Patient) patient.getSelectedItem();
        Doctor d = (Doctor) doctor.getSelectedItem();
        if (p == null || d == null) throw new IllegalArgumentException("Add a patient and doctor, then select both.");
        LocalDateTime when = Validation.appointmentTime(time.getText());
        String notes = reason.getText();
        int id = update ? selectedId : 0;
        Ui.work(this, () -> dao.save(id, p.id, d.id, when, notes), saved -> {
            clear(); query.setText(""); refresh(); Ui.message(this, "Appointment #" + saved + " saved. Open Billing to generate its consultation bill.");
        });
    }

    private void cancel() {
        if (selectedId == 0) throw new IllegalArgumentException("Select an appointment to cancel.");
        int id = selectedId;
        if (JOptionPane.showConfirmDialog(this, "Cancel appointment #" + id + "?", "Cancel appointment",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        Ui.work(this, () -> { dao.cancel(id); return id; }, saved -> {
            clear(); refresh(); Ui.message(this, "Appointment #" + saved + " cancelled. Its record is retained.");
        });
    }

    private void clear() {
        table.clearSelection(); selectedId = 0; reason.setText("");
        time.setText(Validation.DATE_TIME.format(LocalDate.now().plusDays(1).atTime(9, 0)));
        selection.setText("New appointment");
    }

    public void refresh() {
        String search = query.getText();
        Ui.work(this, () -> new Data(patientDAO.search(""), doctorDAO.search(""), dao.search(search)), data -> {
            clear();
            patient.removeAllItems(); for (Patient p : data.patients) patient.addItem(p);
            doctor.removeAllItems(); for (Doctor d : data.doctors) doctor.addItem(d);
            DefaultTableModel model = Ui.clear(table); appointments = data.appointments;
            for (Appointment a : appointments) model.addRow(new Object[]{a.id, a.patientName, a.doctorName,
                    Validation.DATE_TIME.format(a.time), a.status, a.billed ? "Yes" : "No", a.reason});
        });
    }

    private static final class Data {
        final List<Patient> patients;
        final List<Doctor> doctors;
        final List<Appointment> appointments;
        Data(List<Patient> patients, List<Doctor> doctors, List<Appointment> appointments) {
            this.patients = patients; this.doctors = doctors; this.appointments = appointments;
        }
    }
}
