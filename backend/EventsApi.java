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

public final class EventsApi {
    static final List<String> EVENT_CATEGORIES =
        List.of("Heart", "Liver", "Brain", "Lungs", "Stomach", "Cancer", "Kidney");
    static final List<String> EVENT_TYPES =
        List.of("Admit", "Operation", "Success", "Fail", "Death");

    public void handle(HttpExchange exchange) throws IOException {
        if (!exchange.getRequestURI().getPath().equals("/api/events")) {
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
                int patientId = Integer.parseInt(fields.get("patientId"));
                String category = fields.get("category");
                String eventType = fields.get("eventType");
                if (patientId <= 0 || category == null || !EVENT_CATEGORIES.contains(category)
                        || eventType == null || !EVENT_TYPES.contains(eventType)) {
                    throw new IllegalArgumentException("Invalid hospital event");
                }

                try (Connection connection = Database.connect();
                     PreparedStatement statement = connection.prepareStatement(
                         "INSERT INTO hospital_events (patient_id, category, event_type) "
                             + "SELECT ?, ?, ? WHERE EXISTS (SELECT 1 FROM test_results WHERE patient_id = ?)")) {
                    statement.setInt(1, patientId);
                    statement.setString(2, category);
                    statement.setString(3, eventType);
                    statement.setInt(4, patientId);
                    if (statement.executeUpdate() == 0) {
                        throw new IllegalArgumentException("Unknown patient");
                    }
                }
                ApiSupport.reply(exchange, 201, "{\"saved\":true}");
                return;
            }

            if (!exchange.getRequestMethod().equals("GET")) {
                ApiSupport.reply(exchange, 405, "{\"error\":\"method not allowed\"}");
                return;
            }

            String view = ApiSupport.parse(exchange.getRequestURI().getRawQuery()).get("view");
            if ("records".equals(view)) {
                ApiSupport.reply(exchange, 200, listHospitalEvents());
                return;
            }
            ApiSupport.reply(exchange, 200, summarizeEvents());
        } catch (IllegalArgumentException e) {
            ApiSupport.reply(exchange, 400, "{\"error\":\"invalid event; check patient ID, category, and event type\"}");
        } catch (SQLException e) {
            System.err.println("Hospital event database request failed: " + e.getMessage());
            ApiSupport.reply(exchange, 500, "{\"error\":\"hospital events database unavailable\"}");
        }
    }

    static String summarizeEvents() throws SQLException {
        Map<String, long[]> counts = new LinkedHashMap<>();
        for (String category : EVENT_CATEGORIES) {
            counts.put(category, new long[EVENT_TYPES.size()]);
        }

        try (Connection connection = Database.connect();
             Statement statement = connection.createStatement();
             ResultSet results = statement.executeQuery(
                 "SELECT category, event_type, COUNT(*) AS event_count "
                     + "FROM hospital_events GROUP BY category, event_type")) {
            while (results.next()) {
                String category = results.getString("category");
                String eventType = results.getString("event_type");
                int categoryIndex = EVENT_CATEGORIES.indexOf(category);
                int eventIndex = EVENT_TYPES.indexOf(eventType);
                if (categoryIndex < 0 || eventIndex < 0) {
                    throw new SQLException("Unexpected category or event type in hospital_events.");
                }
                counts.get(category)[eventIndex] = results.getLong("event_count");
            }
        }

        List<String> output = new ArrayList<>();
        for (Map.Entry<String, long[]> entry : counts.entrySet()) {
            long[] values = entry.getValue();
            output.add(String.format(Locale.ROOT,
                "{\"category\":\"%s\",\"admit\":%d,\"operation\":%d,"
                    + "\"success\":%d,\"fail\":%d,\"death\":%d}",
                entry.getKey(), values[0], values[1], values[2], values[3], values[4]));
        }
        return "[" + String.join(",", output) + "]";
    }

    static String listHospitalEvents() throws SQLException {
        List<String> output = new ArrayList<>();
        try (Connection connection = Database.connect();
             Statement statement = connection.createStatement();
             ResultSet results = statement.executeQuery(
                 "SELECT patient_id, category, event_type, created_at "
                     + "FROM hospital_events ORDER BY id DESC LIMIT 100")) {
            while (results.next()) {
                output.add(String.format(Locale.ROOT,
                    "{\"patientId\":%d,\"category\":\"%s\",\"eventType\":\"%s\",\"createdAt\":\"%s\"}",
                    results.getInt("patient_id"),
                    ApiSupport.json(results.getString("category")),
                    ApiSupport.json(results.getString("event_type")),
                    ApiSupport.json(results.getTimestamp("created_at").toInstant().toString())));
            }
        }
        return "[" + String.join(",", output) + "]";
    }
}
