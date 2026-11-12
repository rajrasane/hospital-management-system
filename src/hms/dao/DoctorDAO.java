package hms.dao;

import hms.db.Database;
import hms.model.Doctor;
import hms.model.User;
import hms.util.Validation;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public final class DoctorDAO {
    private final User user;

    public DoctorDAO(User user) { User.requireLogin(user); this.user = user; }

    public int save(Doctor doctor) throws SQLException {
        User.requireAdmin(user);
        String name = Validation.required(doctor.name, "Doctor name", 100);
        String specialization = Validation.required(doctor.specialization, "Specialization", 100);
        String phone = Validation.phone(doctor.phone);
        if (doctor.availableFrom == null || doctor.availableUntil == null
                || !doctor.availableFrom.isBefore(doctor.availableUntil)
                || doctor.availableFrom.getMinute() % 30 != 0 || doctor.availableUntil.getMinute() % 30 != 0
                || doctor.availableFrom.getSecond() != 0 || doctor.availableUntil.getSecond() != 0
                || doctor.availableFrom.getNano() != 0 || doctor.availableUntil.getNano() != 0) {
            throw new IllegalArgumentException("Availability must start before it ends, on half-hour boundaries, within one day.");
        }
        if (doctor.fee == null) throw new IllegalArgumentException("Enter a consultation fee.");
        Validation.money(doctor.fee.toPlainString());
        boolean adding = doctor.id == 0;
        String sql = adding ? "INSERT INTO Doctors (full_name, specialization, phone, available_from, available_until, "
                + "available, consultation_fee) VALUES (?, ?, ?, ?, ?, ?, ?)"
                : "UPDATE Doctors SET full_name=?, specialization=?, phone=?, available_from=?, available_until=?, "
                + "available=?, consultation_fee=? WHERE doctor_id=?";
        try (Connection connection = Database.connect();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, name);
            statement.setString(2, specialization);
            statement.setString(3, phone);
            statement.setTime(4, Time.valueOf(doctor.availableFrom));
            statement.setTime(5, Time.valueOf(doctor.availableUntil));
            statement.setBoolean(6, doctor.available);
            statement.setBigDecimal(7, doctor.fee);
            if (!adding) statement.setInt(8, doctor.id);
            if (statement.executeUpdate() != 1) throw new IllegalArgumentException("Doctor no longer exists. Refresh the list.");
            if (!adding) return doctor.id;
            try (ResultSet keys = statement.getGeneratedKeys()) { keys.next(); return keys.getInt(1); }
        }
    }

    public List<Doctor> search(String query) throws SQLException {
        List<Doctor> doctors = new ArrayList<>();
        String sql = "SELECT * FROM Doctors WHERE CAST(doctor_id AS CHAR)=? OR full_name LIKE ? "
                + "OR specialization LIKE ? ORDER BY doctor_id";
        try (Connection connection = Database.connect(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, query.trim());
            statement.setString(2, "%" + query.trim() + "%");
            statement.setString(3, "%" + query.trim() + "%");
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) doctors.add(new Doctor(result.getInt("doctor_id"), result.getString("full_name"),
                        result.getString("specialization"), result.getString("phone"), result.getTime("available_from").toLocalTime(),
                        result.getTime("available_until").toLocalTime(), result.getBoolean("available"),
                        result.getBigDecimal("consultation_fee")));
            }
        }
        return doctors;
    }
}
