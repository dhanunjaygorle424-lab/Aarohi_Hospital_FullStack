import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class HealthSummaryApi {
    static final List<String> HEALTH_CATEGORIES =
        List.of("Heart", "Liver", "Brain", "Lungs", "Stomach", "Cancer", "Kidney");

    public void handle(HttpExchange exchange) throws IOException {
        if (!exchange.getRequestURI().getPath().equals("/api/health-summary")) {
            ApiSupport.reply(exchange, 404, "{\"error\":\"not found\"}");
            return;
        }
        ApiSupport.addCorsHeaders(exchange);
        if (exchange.getRequestMethod().equals("OPTIONS")) {
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
            return;
        }
        if (!exchange.getRequestMethod().equals("GET")) {
            ApiSupport.reply(exchange, 405, "{\"error\":\"method not allowed\"}");
            return;
        }
        try {
            ApiSupport.reply(exchange, 200, summarizeHealth());
        } catch (SQLException e) {
            System.err.println("Health summary database request failed: " + e.getMessage());
            ApiSupport.reply(exchange, 500, "{\"error\":\"health summary database unavailable\"}");
        }
    }

    static String summarizeHealth() throws SQLException {
        Map<String, long[]> totals = new LinkedHashMap<>();
        for (String category : HEALTH_CATEGORIES) {
            totals.put(category, new long[2]);
        }

        try (Connection connection = Database.connect();
             Statement statement = connection.createStatement();
             ResultSet results = statement.executeQuery(
                 "SELECT organ, COUNT(*) AS test_count, "
                     + "SUM(CASE WHEN test_value >= normal_min AND test_value <= normal_max "
                     + "THEN 1 ELSE 0 END) AS normal_count "
                     + "FROM test_results GROUP BY organ")) {
            while (results.next()) {
                String category = results.getString("organ");
                long[] counts = totals.get(category);
                if (counts != null) {
                    counts[0] = results.getLong("test_count");
                    counts[1] = results.getLong("normal_count");
                }
            }
        }

        List<String> output = new ArrayList<>();
        for (Map.Entry<String, long[]> entry : totals.entrySet()) {
            long testCount = entry.getValue()[0];
            long normalCount = entry.getValue()[1];
            String score = testCount == 0 ? "null"
                : String.format(Locale.ROOT, "%.1f", normalCount * 100.0 / testCount);
            output.add(String.format(Locale.ROOT,
                "{\"category\":\"%s\",\"score\":%s,\"tests\":%d,\"normal\":%d}",
                entry.getKey(), score, testCount, normalCount));
        }
        return "[" + String.join(",", output) + "]";
    }
}
