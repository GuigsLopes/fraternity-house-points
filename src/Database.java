import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

public class Database {
    private final Path usersFile;

    public record User(String username, String password, boolean isAdmin) {}

    public Database(String usersFileName) throws IOException {
        this.usersFile = Paths.get(usersFileName);
        if (!Files.exists(usersFile)) {
            Files.writeString(usersFile, "admin|admin123|true" + System.lineSeparator());
            // Creates an admin account automatically so the user can approve activities right away.
        }
    }

    public List<User> getAllUsers() throws IOException {
        List<User> users = new ArrayList<>();
        for (String line : Files.readAllLines(usersFile)) {
            if (line.isBlank()) {
                continue;
            }
            String[] fields = line.split("\\|");
            if (fields.length == 3) {
                users.add(new User(fields[0], fields[1], Boolean.parseBoolean(fields[2])));
            }
        }
        return users;
    }

    public User findUserByUsername(String username) throws IOException {
        for (User user : getAllUsers()) {
            if (user.username().equalsIgnoreCase(username)) {
                return user;
            }
        }
        return null;
    }

    public boolean registerMember(String username, String password) throws IOException {
        String cleanUsername = sanitizeDelimiter(username.trim());
        String cleanPassword = sanitizeDelimiter(password.trim());

        if (cleanUsername.isEmpty() || cleanPassword.isEmpty() || findUserByUsername(cleanUsername) != null) {
            return false;
        }

        String record = cleanUsername + "|" + cleanPassword + "|false" + System.lineSeparator();
        Files.writeString(usersFile, record, StandardOpenOption.APPEND);
        return true;
    }

    private String sanitizeDelimiter(String rawInput) {
        // Changes the "|" so if a user inputs that it does not ruin the dividers in my text file.
        return rawInput.replace("|", "/").replace("\n", " ").replace("\r", "");
    }
}
