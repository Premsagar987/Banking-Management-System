import java.sql.*;
import java.util.Locale;
import java.util.Scanner;

public class User {
    private final Connection connection;
    private final Scanner scanner;

    public User(Connection connection, Scanner scanner) {
        this.connection = connection;
        this.scanner = scanner;
    }

    public void register() {
        scanner.nextLine();
        System.out.print("Enter Full Name: ");
        String name = scanner.nextLine().trim();
        System.out.print("Enter Email: ");
        String email = scanner.nextLine().trim().toLowerCase(Locale.ROOT);
        System.out.print("Enter Password: ");
        String password = scanner.nextLine();
        if (name.isEmpty() || name.length() > 120 || !email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")
                || email.length() > 254 || password.length() < 8 || password.length() > 128) {
            System.out.println("A name, valid email and password of 8–128 characters are required.");
            return;
        }

        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO user(full_name,email,password) VALUES(?,?,?)")) {
            statement.setString(1, name);
            statement.setString(2, email);
            statement.setString(3, CredentialHasher.hash(password));
            statement.executeUpdate();
            System.out.println("Registration Successful!");
        } catch (SQLIntegrityConstraintViolationException e) {
            System.out.println("User already exists!");
        } catch (SQLException e) {
            System.out.println("Registration failed. Verify the database configuration.");
        }
    }

    public String login() {
        scanner.nextLine();
        System.out.print("Enter Email: ");
        String email = scanner.nextLine().trim().toLowerCase(Locale.ROOT);
        System.out.print("Enter Password: ");
        String password = scanner.nextLine();
        if (password.length() > 128) return null;

        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT password FROM user WHERE email=?")) {
            statement.setString(1, email);
            String stored;
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) return null;
                stored = result.getString("password");
            }
            if (!CredentialHasher.verify(password, stored)) return null;
            if (CredentialHasher.isLegacy(stored)) {
                // The conditional write avoids clobbering a concurrent credential change.
                try (PreparedStatement update = connection.prepareStatement(
                        "UPDATE user SET password=? WHERE email=? AND password=?")) {
                    update.setString(1, CredentialHasher.hash(password));
                    update.setString(2, email);
                    update.setString(3, stored);
                    if (update.executeUpdate() != 1) return null;
                }
            }
            System.out.println("Login Successful!");
            return email;
        } catch (SQLException e) {
            System.out.println("Login failed. Verify database setup and credential column lengths.");
            return null;
        }
    }

    public boolean user_exist(String email) {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM user WHERE email=? LIMIT 1")) {
            statement.setString(1, email);
            try (ResultSet result = statement.executeQuery()) { return result.next(); }
        } catch (SQLException e) {
            return false;
        }
    }
}
