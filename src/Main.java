import java.io.IOException;

public class Main {
    public static void main(String[] args) {
        try {
            Database database = new Database("users.txt");
            System.out.println("Users loaded: " + database.getAllUsers().size());
        } catch (IOException exception) {
            System.err.println("Could not start database: " + exception.getMessage());
        }
    }
}
