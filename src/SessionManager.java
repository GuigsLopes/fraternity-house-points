import com.sun.net.httpserver.HttpExchange;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class SessionManager {
    private static final String COOKIE_NAME = "session_id";

    //Remembers who is logged in and handles more than one user without crash.
    private final Map<String, String> activeSessions = new ConcurrentHashMap<>();

    public String createSession(String username) {
        String sessionToken = UUID.randomUUID().toString();
        activeSessions.put(sessionToken, username);
        return sessionToken;
    }

    public String getAuthenticatedUsername(HttpExchange exchange) {
        String sessionToken = extractSessionToken(exchange);
        if (sessionToken == null) {
            return null;
        }
        return activeSessions.get(sessionToken);
    }

    public void destroySession(HttpExchange exchange) {
        String sessionToken = extractSessionToken(exchange);
        if (sessionToken != null) {
            activeSessions.remove(sessionToken);
        }
    }

    public String buildSetCookieHeader(String sessionToken) {
        // Keeps the long cookie safe from other things reading it, so browser scripts can't read the login session.
        return COOKIE_NAME + "=" + sessionToken + "; Path=/; HttpOnly";
    }

    public String buildClearCookieHeader() {
        return COOKIE_NAME + "=; Path=/; Max-Age=0";
    }

    private String extractSessionToken(HttpExchange exchange) {
        String cookieHeader = exchange.getRequestHeaders().getFirst("Cookie");
        if (cookieHeader == null) {
            return null;
        }
        for (String cookiePair : cookieHeader.split(";")) {
            String[] keyValue = cookiePair.trim().split("=", 2);
            if (keyValue.length == 2 && COOKIE_NAME.equals(keyValue[0])) {
                return keyValue[1];
            }
        }
        return null;
    }
}
