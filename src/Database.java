import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Database {
    private final Path usersFile;
    private final Path activitiesFile;

    public record User(String username, String password, boolean isAdmin) {}
    public record Activity(String id, String username, String description, int points, String status) {}

    public Database(String usersFileName) throws IOException {
        this.usersFile = Paths.get(usersFileName);
        this.activitiesFile = Paths.get("activities.txt");

        if (!Files.exists(usersFile)) {
            Files.writeString(usersFile, "admin|admin123|true" + System.lineSeparator());
            // Makes sure an admin account already exists on a brand-new setup so you don't have to edit text files by hand to approve points.
        }
        if (!Files.exists(activitiesFile)) {
            Files.createFile(activitiesFile);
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

    public List<Activity> getAllActivities() throws IOException {
        List<Activity> activities = new ArrayList<>();
        for (String line : Files.readAllLines(activitiesFile)) {
            if (line.isBlank()) {
                continue;
            }
            String[] fields = line.split("\\|");
            if (fields.length == 5) {
                activities.add(new Activity(
                        fields[0],
                        fields[1],
                        fields[2],
                        Integer.parseInt(fields[3]),
                        fields[4]
                ));
            }
        }
        return activities;
    }

    public void addActivity(String username, String description, int points) throws IOException {
        // Gives each request a unique ID so an admin can approve one specific submission without affecting others.
        String id = UUID.randomUUID().toString().substring(0, 8);
        String cleanDescription = sanitizeDelimiter(description.trim());
        String record = id + "|" + username + "|" + cleanDescription + "|" + points + "|PENDING" + System.lineSeparator();
        Files.writeString(activitiesFile, record, StandardOpenOption.APPEND);
    }

    public void approveActivity(String id) throws IOException {
        List<String> updatedLines = new ArrayList<>();
        for (Activity act : getAllActivities()) {
            String status = act.id().equals(id) ? "APPROVED" : act.status();
            updatedLines.add(act.id() + "|" + act.username() + "|" + act.description() + "|" + act.points() + "|" + status);
        }
        Files.write(activitiesFile, updatedLines);
    }

    private String sanitizeDelimiter(String rawInput) {
        // Changes the "|" so if a user inputs that it does not ruin the dividers in my text file.
        return rawInput.replace("|", "/").replace("\n", " ").replace("\r", "");
    }
}
