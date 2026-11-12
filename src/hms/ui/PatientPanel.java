package hms.ui;

import hms.dao.PatientDAO;
import hms.model.Patient;
import hms.model.User;
import hms.util.Validation;
import java.awt.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public final class PatientPanel extends JPanel {
    private final PatientDAO dao;
    private final JTextField name = Ui.field("patientName", 24);
    private final JTextField age = Ui.field("patientAge", 8);
    private final JComboBox<String> gender = new JComboBox<>(new String[]{"Female", "Male", "Other"});
    private final JTextField phone = Ui.field("patientPhone", 20);
    private final JTextField address = Ui.field("patientAddress", 24);
    private final JTextField query = Ui.field("patientSearch", 24);
    private final JTable table = Ui.table("patientsTable", "ID", "Name", "Age", "Gender", "Phone", "Address");
    private List<Patient> patients = List.of();
    private int selectedId;
    private final JLabel selection = new JLabel("New patient");

    public PatientPanel(User user) {
        super(new BorderLayout());
        dao = new PatientDAO(user);
        JPanel page = Ui.page("Patient Management", "Register a patient, or select a row to view and update details.");
        JPanel center = new JPanel(new BorderLayout(12, 18));
        JPanel form = Ui.form();
        Ui.row(form, 0, "Full name *", name);
        Ui.row(form, 1, "Age *", age);
        Ui.row(form, 2, "Gender *", gender);
        Ui.row(form, 3, "Phone *", phone);
        Ui.row(form, 4, "Address", address);
        Ui.row(form, 5, "", Ui.buttons(Ui.button("Add patient", () -> save(false)),
                Ui.button("Update patient", () -> save(true)), Ui.button("Clear form", this::clear)));
        Ui.row(form, 6, "Editing", selection);
        center.add(form, BorderLayout.NORTH);
        JPanel list = new JPanel(new BorderLayout(8, 10));
        query.setToolTipText("Search by patient ID, name or phone. Leave blank to view all.");
        list.add(Ui.searchBar(query, this::refresh), BorderLayout.NORTH);
        list.add(new JScrollPane(table), BorderLayout.CENTER);
        center.add(list, BorderLayout.CENTER);
        page.add(center, BorderLayout.CENTER);
        add(page);
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting() && table.getSelectedRow() >= 0) {
                Patient patient = patients.get(Ui.selected(table));
                selectedId = patient.id;
                name.setText(patient.name);
                age.setText(String.valueOf(patient.age));
                gender.setSelectedItem(patient.gender);
                phone.setText(patient.phone);
                address.setText(patient.address);
                selection.setText("Patient #" + patient.id);
            }
        });
    }

    private void save(boolean update) {
        if (update && selectedId == 0) throw new IllegalArgumentException("Select a patient to update.");
        if (!update && selectedId != 0) throw new IllegalArgumentException("Use Clear form before adding a new patient.");
        Patient patient = new Patient(update ? selectedId : 0, name.getText(), Validation.age(age.getText()),
                (String) gender.getSelectedItem(), phone.getText(), address.getText());
        Ui.work(this, () -> dao.save(patient), id -> {
            clear(); query.setText(""); refresh();
            Ui.message(this, "Patient #" + id + " saved. You can now book an appointment.");
        });
    }

    private void clear() {
        table.clearSelection(); selectedId = 0;
        name.setText(""); age.setText(""); phone.setText(""); address.setText("");
        gender.setSelectedIndex(0); selection.setText("New patient");
    }

    public void refresh() {
        String search = query.getText();
        Ui.work(this, () -> dao.search(search), result -> {
            clear();
            DefaultTableModel model = Ui.clear(table);
            patients = result;
            for (Patient p : result) model.addRow(new Object[]{p.id, p.name, p.age, p.gender, p.phone, p.address});
        });
    }
}
