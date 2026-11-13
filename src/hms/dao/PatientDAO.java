package hms.dao;

import hms.db.Database;
import hms.model.Patient;
import hms.model.User;
import hms.util.Validation;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public final class PatientDAO {
    private final User user;

    public PatientDAO(User user) { User.requireLogin(user); this.user = user; }

    public int save(Patient patient) throws SQLException {
        User.requireLogin(user);
        String name = Validation.required(patient.name, "Patient name", 100);
        Validation.age(String.valueOf(patient.age));
        if (!List.of("Female", "Male", "Other").contains(patient.gender)) {
            throw new IllegalArgumentException("Select a gender.");
        }
        String phone = Validation.phone(patient.phone);
        String address = Validation.optional(patient.address, "Address", 250);
        boolean adding = patient.id == 0;
        String sql = adding ? "INSERT INTO Patients (full_name, age, gender, phone, address) VALUES (?, ?, ?, ?, ?)"
                : "UPDATE Patients SET full_name=?, age=?, gender=?, phone=?, address=? WHERE patient_id=?";
        try (Connection connection = Database.connect();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, name);
            statement.setInt(2, patient.age);
            statement.setString(3, patient.gender);
            statement.setString(4, phone);
            statement.setString(5, address);
            if (!adding) statement.setInt(6, patient.id);
            if (statement.executeUpdate() != 1) throw new IllegalArgumentException("Patient no longer exists. Refresh the list.");
            if (!adding) return patient.id;
            try (ResultSet keys = statement.getGeneratedKeys()) { keys.next(); return keys.getInt(1); }
        }
    }

    public List<Patient> search(String query) throws SQLException {
        List<Patient> patients = new ArrayList<>();
        String sql = "SELECT * FROM Patients WHERE CAST(patient_id AS CHAR) = ? "
                + "OR full_name LIKE ? OR phone LIKE ? ORDER BY patient_id DESC";
        try (Connection connection = Database.connect(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, query.trim());
            statement.setString(2, "%" + query.trim() + "%");
            statement.setString(3, "%" + query.trim() + "%");
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) patients.add(new Patient(result.getInt("patient_id"), result.getString("full_name"),
                        result.getInt("age"), result.getString("gender"), result.getString("phone"), result.getString("address")));
            }
        }
        return patients;
    }
}
