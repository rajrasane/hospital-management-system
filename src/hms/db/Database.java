package hms.db;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/** Opens one JDBC connection per operation; try-with-resources closes it. */
public final class Database {
    private Database() { }

    public static Connection connect() throws SQLException {
        Path file = Path.of(System.getProperty("hms.config", "config/database.properties"));
        Properties config = new Properties();
        try (InputStream input = Files.newInputStream(file)) {
            config.load(input);
        } catch (IOException ex) {
            throw new SQLException("Cannot read " + file + ". Copy the example configuration first.", ex);
        }
        for (String key : new String[]{"db.url", "db.user", "db.password"}) {
            if (config.getProperty(key) == null) {
                throw new SQLException("Missing configuration property: " + key);
            }
        }
        return DriverManager.getConnection(config.getProperty("db.url"),
                config.getProperty("db.user"), config.getProperty("db.password"));
    }
}
