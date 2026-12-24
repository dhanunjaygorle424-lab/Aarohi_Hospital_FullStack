import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;

public final class Database {
    static final Path DATA = Path.of("results.tsv");
    static final String DB_URL = System.getenv().getOrDefault(
        "MYSQL_URL", "jdbc:mysql://localhost:3306/hospital_diagnostics");

    private Database() {
    }

    static Connection connect() throws SQLException {
        String user = System.getenv("MYSQL_USER");
        String password = System.getenv("MYSQL_PASSWORD");
        if (user == null || user.isBlank() || password == null) {
            throw new SQLException("Set MYSQL_USER and MYSQL_PASSWORD before starting the server.");
        }
        return DriverManager.getConnection(DB_URL, user, password);
    }

    static void initialize() throws SQLException, IOException {
        try (Connection connection = connect(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                CREATE TABLE IF NOT EXISTS test_results (
                    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
                    patient_id INT NOT NULL,
                    patient_name VARCHAR(255) NOT NULL,
                    organ VARCHAR(64) NOT NULL,
                    test_name VARCHAR(255) NOT NULL,
                    test_value DOUBLE NOT NULL,
                    normal_min DOUBLE NOT NULL,
                    normal_max DOUBLE NOT NULL,
                    INDEX idx_test_results_patient (patient_id)
                )
                """);
            statement.executeUpdate("""
                CREATE TABLE IF NOT EXISTS app_migrations (
                    migration_key VARCHAR(100) NOT NULL PRIMARY KEY,
                    completed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
                )
                """);
            statement.executeUpdate("""
                CREATE TABLE IF NOT EXISTS hospital_events (
                    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
                    patient_id INT NOT NULL,
                    category VARCHAR(32) NOT NULL,
                    event_type VARCHAR(16) NOT NULL,
                    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    INDEX idx_hospital_events_category_type (category, event_type),
                    INDEX idx_hospital_events_patient (patient_id)
                )
                """);
        }

        try (Connection connection = connect()) {
            connection.setAutoCommit(false);
            try {
                boolean migrated;
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT 1 FROM app_migrations WHERE migration_key = ?")) {
                    statement.setString(1, "results-tsv-to-mysql");
                    try (var result = statement.executeQuery()) {
                        migrated = result.next();
                    }
                }

                if (!migrated) {
                    if (Files.exists(DATA)) {
                        try (PreparedStatement insert = connection.prepareStatement(
                                "INSERT INTO test_results "
                                    + "(patient_id, patient_name, organ, test_name, test_value, normal_min, normal_max) "
                                    + "VALUES (?, ?, ?, ?, ?, ?, ?)")) {
                            for (String line : Files.readAllLines(DATA)) {
                                String[] fields = line.split("\t", -1);
                                if (fields.length != 7) {
                                    throw new IOException("Invalid legacy result row in " + DATA);
                                }
                                insert.setInt(1, Integer.parseInt(fields[0]));
                                insert.setString(2, fields[1]);
                                insert.setString(3, fields[2]);
                                insert.setString(4, fields[3]);
                                insert.setDouble(5, Double.parseDouble(fields[4]));
                                insert.setDouble(6, Double.parseDouble(fields[5]));
                                insert.setDouble(7, Double.parseDouble(fields[6]));
                                insert.addBatch();
                            }
                            insert.executeBatch();
                        }
                    }
                    try (PreparedStatement statement = connection.prepareStatement(
                            "INSERT INTO app_migrations (migration_key) VALUES (?)")) {
                        statement.setString(1, "results-tsv-to-mysql");
                        statement.executeUpdate();
                    }
                }
                connection.commit();
            } catch (SQLException | IOException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        }
    }
}
