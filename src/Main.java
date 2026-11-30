import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;

public class Main {
    private static final int SERVER_PORT = 8080;

    public static void main(String[] args) {
        try {
            Database database = new Database("users.txt");
            SessionManager sessionManager = new SessionManager();
            WebController controller = new WebController(database, sessionManager);

            // Starts java's web server.
            HttpServer server = HttpServer.create(new InetSocketAddress(SERVER_PORT), 0);
            server.createContext("/", controller::handleRoot);
            server.createContext("/login", controller::handleLogin);
            server.createContext("/logout", controller::handleLogout);
            server.createContext("/dashboard", controller::handleDashboard);
            server.createContext("/submit", controller::handleSubmit);
            server.createContext("/approve", controller::handleApprove);

            server.setExecutor(null);
            server.start();
            System.out.println("Server running at http://localhost:" + SERVER_PORT);
        } catch (IOException exception) {
            System.err.println("Failed to start server: " + exception.getMessage());
        }
    }
}
