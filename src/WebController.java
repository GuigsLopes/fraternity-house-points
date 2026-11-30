import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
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

        Database.User currentUser = database.findUserByUsername(username);
        boolean isAdmin = currentUser != null && currentUser.isAdmin();
        List<Database.Activity> activities = database.getAllActivities();

        // Only adds up approved points so fake requests do not get accounted for.
        Map<String, Integer> totals = new HashMap<>();
        for (Database.Activity act : activities) {
            if ("APPROVED".equals(act.status())) {
                totals.put(act.username(), totals.getOrDefault(act.username(), 0) + act.points());
            }
        }

        StringBuilder leaderboardHtml = new StringBuilder();
        for (Map.Entry<String, Integer> entry : totals.entrySet()) {
            leaderboardHtml.append("<tr><td>")
                    .append(escapeHtml(entry.getKey()))
                    .append("</td><td>")
                    .append(entry.getValue())
                    .append("</td></tr>");
        }
        if (leaderboardHtml.length() == 0) {
            leaderboardHtml.append("<tr><td colspan='2'>No approved points yet.</td></tr>");
        }

        StringBuilder activityHtml = new StringBuilder();
        for (Database.Activity act : activities) {
            String actionCell = "-";
            if (isAdmin && "PENDING".equals(act.status())) {
                actionCell = "<form action='/approve' method='POST' style='margin:0;'>"
                        + "<input type='hidden' name='id' value='" + escapeHtml(act.id()) + "'>"
                        + "<button type='submit'>Approve</button></form>";
            }

            activityHtml.append("<tr>")
                    .append("<td>").append(escapeHtml(act.username())).append("</td>")
                    .append("<td>").append(escapeHtml(act.description())).append("</td>")
                    .append("<td>").append(act.points()).append("</td>")
                    .append("<td>").append(escapeHtml(act.status())).append("</td>")
                    .append("<td>").append(actionCell).append("</td>")
                    .append("</tr>");
        }

        String html = Files.readString(Paths.get("dashboard.html"))
                .replace("{{USERNAME}}", escapeHtml(username))
                .replace("{{LEADERBOARD_ROWS}}", leaderboardHtml.toString())
                .replace("{{ACTIVITY_ROWS}}", activityHtml.toString());

        sendHtmlResponse(exchange, html);
    }

    public void handleSubmit(HttpExchange exchange) throws IOException {
        String username = sessionManager.getAuthenticatedUsername(exchange);
        if (username == null) {
            redirectTo(exchange, "/login");
            return;
        }

        if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            Map<String, String> formFields = parseFormBody(exchange);
            String description = formFields.getOrDefault("description", "").trim();
            String pointsStr = formFields.getOrDefault("points", "0").trim();
            int points = Integer.parseInt(pointsStr);

            if (!description.isEmpty() && points > 0) {
                database.addActivity(username, description, points);
            }
        }
        redirectTo(exchange, "/dashboard");
    }

    public void handleApprove(HttpExchange exchange) throws IOException {
        String username = sessionManager.getAuthenticatedUsername(exchange);
        Database.User currentUser = username != null ? database.findUserByUsername(username) : null;

        // Makes sure only admins can approve requests, so regular members do not try to approve their own points.
        if (currentUser != null && currentUser.isAdmin() && "POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            Map<String, String> formFields = parseFormBody(exchange);
            String id = formFields.get("id");
            if (id != null) {
                database.approveActivity(id);
            }
        }
        redirectTo(exchange, "/dashboard");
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
        // Makes sure "<" and ">" are not read as HTML text, so what a user types can't break the webpage.
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
