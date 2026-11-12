package hms.dao;

import hms.db.Database;
import hms.model.Appointment;
import hms.model.User;
import hms.util.Validation;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public final class AppointmentDAO {
    private final User user;

    public AppointmentDAO(User user) { User.requireLogin(user); this.user = user; }

    public int save(int id, int patientId, int doctorId, LocalDateTime time, String reason) throws SQLException {
        User.requireLogin(user);
        Validation.slot(time);
        reason = Validation.optional(reason, "Reason", 250);
        if (patientId <= 0 || doctorId <= 0) throw new IllegalArgumentException("Select a patient and a doctor.");
        try (Connection connection = Database.connect()) {
            connection.setAutoCommit(false);
            try {
                if (id != 0) requireEditable(connection, id);
                // Lock the doctor while checking the current availability and saving.
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT available, available_from, available_until FROM Doctors WHERE doctor_id=? FOR UPDATE")) {
                    statement.setInt(1, doctorId);
                    try (ResultSet result = statement.executeQuery()) {
                        if (!result.next() || !result.getBoolean("available")) {
                            throw new IllegalArgumentException("This doctor is unavailable.");
                        }
                        LocalTime start = time.toLocalTime();
                        LocalTime from = result.getTime("available_from").toLocalTime();
                        LocalTime until = result.getTime("available_until").toLocalTime();
                        if (start.isBefore(from) || start.plusMinutes(30).isAfter(until)
                                || !start.plusMinutes(30).isAfter(start)) {
                            throw new IllegalArgumentException("Choose a full 30-minute slot within " + from + " to " + until + ".");
                        }
                    }
                }
                String sql = id == 0 ? "INSERT INTO Appointments (patient_id, doctor_id, appointment_at, reason, created_by) "
                        + "VALUES (?, ?, ?, ?, ?)" : "UPDATE Appointments SET patient_id=?, doctor_id=?, appointment_at=?, "
                        + "reason=? WHERE appointment_id=?";
                int savedId = id;
                try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    statement.setInt(1, patientId);
                    statement.setInt(2, doctorId);
                    statement.setTimestamp(3, Timestamp.valueOf(time));
                    statement.setString(4, reason);
                    statement.setInt(5, id == 0 ? user.id : id);
                    statement.executeUpdate();
                    if (id == 0) {
                        try (ResultSet keys = statement.getGeneratedKeys()) { keys.next(); savedId = keys.getInt(1); }
                    }
                }
                connection.commit();
                return savedId;
            } catch (SQLException | RuntimeException ex) {
                connection.rollback();
                if (ex instanceof SQLException && ((SQLException) ex).getErrorCode() == 1062) {
                    throw new IllegalArgumentException("The doctor or patient already has a booking in this time slot.");
                }
                throw ex;
            }
        }
    }

    public void cancel(int id) throws SQLException {
        User.requireLogin(user);
        try (Connection connection = Database.connect()) {
            connection.setAutoCommit(false);
            try {
                requireEditable(connection, id);
                try (PreparedStatement statement = connection.prepareStatement(
                        "UPDATE Appointments SET status='CANCELLED' WHERE appointment_id=?")) {
                    statement.setInt(1, id);
                    statement.executeUpdate();
                }
                connection.commit();
            } catch (SQLException | RuntimeException ex) { connection.rollback(); throw ex; }
        }
    }

    // Billing and editing both lock this appointment, so they cannot change it together.
    static void requireEditable(Connection connection, int id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT status FROM Appointments WHERE appointment_id=? FOR UPDATE")) {
            statement.setInt(1, id);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) throw new IllegalArgumentException("Appointment no longer exists.");
                if (!"BOOKED".equals(result.getString(1))) throw new IllegalArgumentException("This appointment is cancelled.");
            }
        }
        try (PreparedStatement statement = connection.prepareStatement("SELECT bill_id FROM Bills WHERE appointment_id=?")) {
            statement.setInt(1, id);
            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) throw new IllegalArgumentException("This appointment already has a bill and cannot be changed.");
            }
        }
    }

    public List<Appointment> search(String query) throws SQLException {
        List<Appointment> appointments = new ArrayList<>();
        String sql = "SELECT a.*, p.full_name AS patient_name, d.full_name AS doctor_name, b.bill_id "
                + "FROM Appointments a JOIN Patients p ON p.patient_id=a.patient_id "
                + "JOIN Doctors d ON d.doctor_id=a.doctor_id LEFT JOIN Bills b ON b.appointment_id=a.appointment_id "
                + "WHERE CAST(a.appointment_id AS CHAR)=? OR p.full_name LIKE ? OR d.full_name LIKE ? "
                + "OR CAST(a.appointment_at AS CHAR) LIKE ? ORDER BY a.appointment_at DESC, a.appointment_id DESC";
        try (Connection connection = Database.connect(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, query.trim());
            for (int i = 2; i <= 4; i++) statement.setString(i, "%" + query.trim() + "%");
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) appointments.add(new Appointment(result.getInt("appointment_id"),
                        result.getInt("patient_id"), result.getInt("doctor_id"), result.getString("patient_name"),
                        result.getString("doctor_name"), result.getTimestamp("appointment_at").toLocalDateTime(),
                        result.getString("status"), result.getString("reason"), result.getObject("bill_id") != null));
            }
        }
        return appointments;
    }
}
