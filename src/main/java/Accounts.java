import java.sql.*;
import java.math.BigDecimal;
import java.util.Scanner;

public class Accounts {

    private Connection connection;
    private Scanner scanner;

    public Accounts(Connection connection, Scanner scanner) {
        this.connection = connection;
        this.scanner = scanner;
    }

    public long open_account(String email) {

        // Create new account
        if (!account_exist(email)) {

            String open_account_query =
                    "INSERT INTO Accounts(account_number, full_name, email, balance, security_pin) VALUES(?, ?, ?, ?, ?)";

            scanner.nextLine();

            System.out.print("Enter Full Name: ");
            String full_name = scanner.nextLine();

            System.out.print("Enter Initial Amount: ");
            BigDecimal balance;
            while (true) {
                try {
                    balance = Money.parse(scanner.nextLine(), true);
                    break;
                } catch (IllegalArgumentException e) {
                    System.out.print(e.getMessage() + " Try again: ");
                }
            }

            System.out.print("Enter Security Pin: ");
            String security_pin = scanner.nextLine();
            while (!security_pin.matches("[0-9]{4,8}")) {
                System.out.print("Enter a 4–8 digit PIN: ");
                security_pin = scanner.nextLine();
            }

            try {
                long account_number = generateAccountNumber();

                PreparedStatement preparedStatement =
                        connection.prepareStatement(open_account_query);

                preparedStatement.setLong(1, account_number);
                preparedStatement.setString(2, full_name);
                preparedStatement.setString(3, email);
                preparedStatement.setBigDecimal(4, balance);
                preparedStatement.setString(5, CredentialHasher.hash(security_pin));

                int rowsAffected = preparedStatement.executeUpdate();

                if (rowsAffected > 0) {
                    return account_number;
                } else {
                    throw new RuntimeException("account Creation failed!!");
                }

            } catch (SQLException e) {
                e.printStackTrace();
            }
        }

        throw new RuntimeException("account Already Exist");
    }


    public long getAccount_number(String email) {

        String query =
                "SELECT account_number FROM Accounts WHERE email = ?";

        try {
            PreparedStatement preparedStatement =
                    connection.prepareStatement(query);

            preparedStatement.setString(1, email);

            ResultSet resultSet = preparedStatement.executeQuery();

            if (resultSet.next()) {
                return resultSet.getLong("account_number");
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        throw new RuntimeException("account Number Doesn't Exist!");
    }


    // Generate new account number
    private long generateAccountNumber() {

        try {
            Statement statement = connection.createStatement();

            ResultSet resultSet = statement.executeQuery(
                    "SELECT account_number FROM Accounts " +
                            "ORDER BY account_number DESC LIMIT 1"
            );

            if (resultSet.next()) {
                long last_account_number =
                        resultSet.getLong("account_number");

                return last_account_number + 1;
            } else {
                return 10000100;
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return 10000100;
    }


    public boolean account_exist(String email) {

        String query =
                "SELECT account_number FROM Accounts WHERE email = ?";

        try {
            PreparedStatement preparedStatement =
                    connection.prepareStatement(query);

            preparedStatement.setString(1, email);

            ResultSet resultSet = preparedStatement.executeQuery();

            if (resultSet.next()) {
                return true;
            } else {
                return false;
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return false;
    }
}