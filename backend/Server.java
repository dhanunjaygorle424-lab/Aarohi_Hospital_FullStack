import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.Set;

public class Server {
    public static void main(String[] args) throws IOException, SQLException {
        Database.initialize();
        HttpServer s = HttpServer.create(new InetSocketAddress(System.getenv().containsKey("PORT") ? "0.0.0.0" : "localhost", Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"))), 0);
        s.createContext("/api/results", new ResultsApi()::handle);
        s.createContext("/api/events", new EventsApi()::handle);
        s.createContext("/api/health-summary", new HealthSummaryApi()::handle);
        s.createContext("/", ex -> {
            String path = ex.getRequestURI().getPath();
            if (!Set.of("/", "/index.html", "/styles.css", "/app.js").contains(path)) {
                ApiSupport.reply(ex, 404, "{\"error\":\"not found\"}");
                return;
            }
            if (!ex.getRequestMethod().equals("GET")) {
                ApiSupport.reply(ex, 405, "{\"error\":\"method not allowed\"}");
                return;
            }
            String file = path.equals("/") ? "index.html" : path.substring(1);
            String type = file.endsWith(".css") ? "text/css" : file.endsWith(".js") ? "text/javascript" : "text/html";
            ApiSupport.send(ex, 200, type, Files.readAllBytes(Path.of("../frontend", file)));
        });
        s.start();
        System.out.println("Open http://localhost:8080");
    }
}
