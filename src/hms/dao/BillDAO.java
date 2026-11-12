package hms.dao;

import hms.db.Database;
import hms.model.Bill;
import hms.model.User;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public final class BillDAO {
    private final User user;

    public BillDAO(User user) { User.requireLogin(user); this.user = user; }

    public int generate(int appointmentId) throws SQLException {
        User.requireLogin(user);
        try (Connection connection = Database.connect()) {
            connection.setAutoCommit(false);
            try {
                AppointmentDAO.requireEditable(connection, appointmentId);
                // Read the fee from the database, never from an editable amount field.
                String sql = "INSERT INTO Bills (appointment_id, patient_name, doctor_name, amount, created_by) "
                        + "SELECT a.appointment_id, p.full_name, d.full_name, d.consultation_fee, ? "
                        + "FROM Appointments a JOIN Patients p ON p.patient_id=a.patient_id "
                        + "JOIN Doctors d ON d.doctor_id=a.doctor_id WHERE a.appointment_id=?";
                int id;
                try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    statement.setInt(1, user.id);
                    statement.setInt(2, appointmentId);
                    if (statement.executeUpdate() != 1) throw new IllegalArgumentException("Appointment no longer exists.");
                    try (ResultSet keys = statement.getGeneratedKeys()) { keys.next(); id = keys.getInt(1); }
                }
                connection.commit();
                return id;
            } catch (SQLException | RuntimeException ex) { connection.rollback(); throw ex; }
        }
    }

    public List<Bill> search(String query) throws SQLException {
        List<Bill> bills = new ArrayList<>();
        String sql = "SELECT * FROM Bills WHERE CAST(bill_id AS CHAR)=? OR CAST(appointment_id AS CHAR)=? "
                + "OR patient_name LIKE ? OR doctor_name LIKE ? ORDER BY bill_id DESC";
        try (Connection connection = Database.connect(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, query.trim());
            statement.setString(2, query.trim());
            statement.setString(3, "%" + query.trim() + "%");
            statement.setString(4, "%" + query.trim() + "%");
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) bills.add(new Bill(result.getInt("bill_id"), result.getInt("appointment_id"),
                        result.getString("patient_name"), result.getString("doctor_name"), result.getBigDecimal("amount"),
                        result.getTimestamp("created_at").toLocalDateTime()));
            }
        }
        return bills;
    }
}
