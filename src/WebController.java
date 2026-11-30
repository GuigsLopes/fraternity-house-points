import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

public class WebController {
    private final Database database;
    private final SessionManager sessionManager;

    public WebController(Database database, SessionManager sessionManager) {
        this.database = database;
        this.sessionManager = sessionManager;
    }

    public void handleRoot(HttpExchange exchange) throws IOException {
        String username = sessionManager.getAuthenticatedUsername(exchange);
        redirectTo(exchange, username == null ? "/login" : "/dashboard");
    }

    public void handleLogin(HttpExchange exchange) throws IOException {
        if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            renderLoginPage(exchange, "");
            return;
        }

        Map<String, String> formFields = parseFormBody(exchange);
        String username = formFields.getOrDefault("username", "").trim();
        String password = formFields.getOrDefault("password", "").trim();
        String action = formFields.getOrDefault("action", "login");

        if ("register".equals(action)) {
            boolean created = database.registerMember(username, password);
            String feedback = created
                    ? "Account created. You can now log in."
                    : "Username is invalid or already taken.";
            renderLoginPage(exchange, feedback);
            return;
        }

        Database.User matchedUser = database.findUserByUsername(username);
        if (matchedUser != null && matchedUser.password().equals(password)) {
            String token = sessionManager.createSession(matchedUser.username());
            exchange.getResponseHeaders().add("Set-Cookie", sessionManager.buildSetCookieHeader(token));
            redirectTo(exchange, "/dashboard");
            return;
        }

        renderLoginPage(exchange, "Invalid username or password.");
    }

    public void handleLogout(HttpExchange exchange) throws IOException {
        sessionManager.destroySession(exchange);
        exchange.getResponseHeaders().add("Set-Cookie", sessionManager.buildClearCookieHeader());
        redirectTo(exchange, "/login");
    }

    public void handleDashboard(HttpExchange exchange) throws IOException {
        String username = sessionManager.getAuthenticatedUsername(exchange);
        if (username == null) {
            redirectTo(exchange, "/login");
            return;
        }

        // Temporary page to make sure the login is working.
        String placeholderHtml = "<h2>Logged in as " + escapeHtml(username) + "</h2>"
                + "<p>Dashboard coming next.</p>"
                + "<a href='/logout'>Logout</a>";
        sendHtmlResponse(exchange, placeholderHtml);
    }

    private void renderLoginPage(HttpExchange exchange, String message) throws IOException {
        String html = Files.readString(Paths.get("login.html")).replace("{{ERROR_MESSAGE}}", escapeHtml(message));
        sendHtmlResponse(exchange, html);
    }

    private Map<String, String> parseFormBody(HttpExchange exchange) throws IOException {
        String rawBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> fields = new HashMap<>();
        for (String pair : rawBody.split("&")) {
            String[] keyValue = pair.split("=", 2);
            if (keyValue.length == 2) {
                String decodedKey = URLDecoder.decode(keyValue[0], StandardCharsets.UTF_8);
                String decodedValue = URLDecoder.decode(keyValue[1], StandardCharsets.UTF_8);
                fields.put(decodedKey, decodedValue);
            }
        }
        return fields;
    }

    private void sendHtmlResponse(HttpExchange exchange, String html) throws IOException {
        byte[] responseBytes = html.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        exchange.sendResponseHeaders(200, responseBytes.length);
        exchange.getResponseBody().write(responseBytes);
        exchange.close();
    }

    private void redirectTo(HttpExchange exchange, String location) throws IOException {
        exchange.getResponseHeaders().set("Location", location);
        exchange.sendResponseHeaders(302, -1);
        exchange.close();
    }

    private String escapeHtml(String text) {
        // Makes sure "<" and ">" are not read as HTML text.
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
