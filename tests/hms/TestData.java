package hms;

import hms.db.Database;
import java.sql.*;

/** Both test programs refuse to write to the demonstration database. */
final class TestData implements AutoCloseable {
    final String prefix = "TEST_" + Long.toString(System.nanoTime(), 36) + "_";

    TestData() throws SQLException {
        try (Connection connection = Database.connect()) {
            if (!"hospital_management_test".equals(connection.getCatalog())) {
                throw new IllegalStateException("Tests require the isolated hospital_management_test database.");
            }
        }
    }

    @Override public void close() throws SQLException {
        try (Connection connection = Database.connect()) {
            connection.setAutoCommit(false);
            try {
                // Only remove rows made by this test run, in foreign-key order.
                String[] statements = {
                    "DELETE b FROM Bills b JOIN Appointments a ON a.appointment_id=b.appointment_id "
                            + "JOIN Patients p ON p.patient_id=a.patient_id WHERE p.full_name LIKE ?",
                    "DELETE a FROM Appointments a JOIN Patients p ON p.patient_id=a.patient_id WHERE p.full_name LIKE ?",
                    "DELETE FROM Patients WHERE full_name LIKE ?",
                    "DELETE FROM Doctors WHERE full_name LIKE ?",
                    "DELETE FROM Users WHERE username LIKE ?"
                };
                for (String sql : statements) {
                    try (PreparedStatement statement = connection.prepareStatement(sql)) {
                        statement.setString(1, prefix + "%"); statement.executeUpdate();
                    }
                }
                connection.commit();
            } catch (SQLException ex) { connection.rollback(); throw ex; }
        }
    }
}
