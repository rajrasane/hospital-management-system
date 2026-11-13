package hms.dao;

import hms.db.Database;
import hms.model.User;
import hms.util.Passwords;
import hms.util.Validation;
import java.sql.*;

public final class UserDAO {
    public User login(String username, char[] password) throws SQLException {
        username = Validation.required(username, "Username", 50);
        if (password == null || password.length == 0) throw new IllegalArgumentException("Enter your password.");
        String sql = "SELECT user_id, username, role, password_salt, password_hash FROM Users "
                + "WHERE username = ? AND active = TRUE";
        try (Connection connection = Database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            try (ResultSet result = statement.executeQuery()) {
                if (result.next() && Passwords.matches(password, result.getString("password_salt"),
                        result.getString("password_hash"))) {
                    return new User(result.getInt("user_id"), result.getString("username"), result.getString("role"));
                }
            }
        }
        return null;
    }
}
