import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ResultsApi {
    static final List<String> HEALTH_CATEGORIES =
        List.of("Heart", "Liver", "Brain", "Lungs", "Stomach", "Cancer", "Kidney");

    public void handle(HttpExchange exchange) throws IOException {
        if (!exchange.getRequestURI().getPath().equals("/api/results")) {
            ApiSupport.reply(exchange, 404, "{\"error\":\"not found\"}");
            return;
        }
        ApiSupport.addCorsHeaders(exchange);
        if (exchange.getRequestMethod().equals("OPTIONS")) {
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
            return;
        }

        try {
            if (exchange.getRequestMethod().equals("POST")) {
                Map<String, String> fields = ApiSupport.parse(
                    new String(exchange.getRequestBody().readNBytes(16385), StandardCharsets.UTF_8));
                int id = Integer.parseInt(fields.get("id"));
                double value = Double.parseDouble(ApiSupport.required(fields, "value"));
                double min = Double.parseDouble(ApiSupport.required(fields, "min"));
                double max = Double.parseDouble(ApiSupport.required(fields, "max"));
                if (!Double.isFinite(value) || !Double.isFinite(min) || !Double.isFinite(max)
                        || min > max || id <= 0 || fields.get("organ") == null
                        || !HEALTH_CATEGORIES.contains(fields.get("organ"))) {
                    throw new IllegalArgumentException("Invalid numeric range");
                }

                try (Connection connection = Database.connect();
                     PreparedStatement statement = connection.prepareStatement(
                         "INSERT INTO test_results "
                             + "(patient_id, patient_name, organ, test_name, test_value, normal_min, normal_max) "
                             + "VALUES (?, ?, ?, ?, ?, ?, ?)")) {
                    statement.setInt(1, id);
                    statement.setString(2, ApiSupport.clean(fields.get("name")));
                    statement.setString(3, ApiSupport.clean(fields.get("organ")));
                    statement.setString(4, ApiSupport.clean(fields.get("test")));
                    statement.setDouble(5, value);
                    statement.setDouble(6, min);
                    statement.setDouble(7, max);
                    statement.executeUpdate();
                }
                ApiSupport.reply(exchange, 201, "{\"saved\":true}");
                return;
            }

            if (!exchange.getRequestMethod().equals("GET")) {
                ApiSupport.reply(exchange, 405, "{\"error\":\"method not allowed\"}");
                return;
            }

            String id = ApiSupport.parse(exchange.getRequestURI().getRawQuery()).get("id");
            if (id == null || id.isBlank()) {
                ApiSupport.reply(exchange, 200, summarizeResults());
                return;
            }

            List<String> output = new ArrayList<>();
            try (Connection connection = Database.connect();
                 PreparedStatement statement = connection.prepareStatement(
                     "SELECT patient_name, organ, test_name, test_value, normal_min, normal_max "
                         + "FROM test_results WHERE patient_id = ? ORDER BY organ, id")) {
                statement.setInt(1, Integer.parseInt(id));
                try (ResultSet results = statement.executeQuery()) {
                    while (results.next()) {
                        double value = results.getDouble("test_value");
                        double min = results.getDouble("normal_min");
                        double max = results.getDouble("normal_max");
                        String status = value < min ? "LOW" : value > max ? "HIGH" : "NORMAL";
                        output.add(String.format(Locale.ROOT,
                            "{\"name\":\"%s\",\"organ\":\"%s\",\"test\":\"%s\","
                                + "\"value\":%s,\"status\":\"%s\",\"grade\":\"%s\"}",
                            ApiSupport.json(results.getString("patient_name")),
                            ApiSupport.json(results.getString("organ")),
                            ApiSupport.json(results.getString("test_name")),
                            Double.toString(value), status, grade(value, min, max)));
                    }
                }
            }
            ApiSupport.reply(exchange, 200, "[" + String.join(",", output) + "]");
        } catch (IllegalArgumentException e) {
            ApiSupport.reply(exchange, 400, "{\"error\":\"invalid input\"}");
        } catch (SQLException e) {
            System.err.println("Database request failed: " + e.getMessage());
            ApiSupport.reply(exchange, 500, "{\"error\":\"database unavailable\"}");
        }
    }

    static String grade(double value, double min, double max) {
        if (value >= min && value <= max) return "A";
        double reference = value < min ? min : max;
        if (reference == 0) return "C";
        double deviation = Math.abs(value - reference) / Math.abs(reference);
        return deviation <= 0.10 ? "B" : "C";
    }

    static String summarizeResults() throws SQLException {
        Map<Integer, int[]> summaries = new LinkedHashMap<>();
        Map<Integer, String> names = new LinkedHashMap<>();
        try (Connection connection = Database.connect();
             Statement statement = connection.createStatement();
             ResultSet results = statement.executeQuery(
                 "SELECT patient_id, patient_name, test_value, normal_min, normal_max "
                     + "FROM test_results ORDER BY id")) {
            while (results.next()) {
                int patientId = results.getInt("patient_id");
                int[] counts = summaries.computeIfAbsent(patientId, key -> new int[2]);
                counts[0]++;
                double value = results.getDouble("test_value");
                if (value < results.getDouble("normal_min") || value > results.getDouble("normal_max")) {
                    counts[1]++;
                }
                names.put(patientId, results.getString("patient_name"));
            }
        }

        List<String> output = new ArrayList<>();
        for (Map.Entry<Integer, int[]> entry : summaries.entrySet()) {
            int patientId = entry.getKey();
            int[] counts = entry.getValue();
            output.add(String.format(Locale.ROOT,
                "{\"id\":%d,\"name\":\"%s\",\"tests\":%d,\"abnormal\":%d}",
                patientId, ApiSupport.json(names.get(patientId)), counts[0], counts[1]));
        }
        return "[" + String.join(",", output) + "]";
    }
}
