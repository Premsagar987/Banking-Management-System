import java.math.BigDecimal;
import java.sql.*;
import java.util.Scanner;

/** All balance changes happen in transactions; withdrawals are guarded by available funds. */
public class AccountManager {
    private final Connection connection;
    private final Scanner scanner;

    AccountManager(Connection connection, Scanner scanner) {
        this.connection = connection;
        this.scanner = scanner;
    }

    private BigDecimal readAmount() {
        System.out.print("Enter Amount: ");
        try {
            return Money.parse(scanner.nextLine(), false);
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
            return null;
        }
    }

    private String readPin() {
        System.out.print("Enter Security Pin: ");
        return scanner.nextLine();
    }

    public void credit_money(long account) throws SQLException {
        scanner.nextLine();
        BigDecimal amount = readAmount();
        if (amount == null) return;
        change(account, 0, amount, readPin(), false);
    }

    public void debit_money(long account) throws SQLException {
        scanner.nextLine();
        BigDecimal amount = readAmount();
        if (amount == null) return;
        change(account, 0, amount, readPin(), true);
    }

    public void transfer_money(long sender) throws SQLException {
        scanner.nextLine();
        System.out.print("Enter Receiver Account Number: ");
        long receiver;
        try { receiver = Long.parseLong(scanner.nextLine().trim()); }
        catch (NumberFormatException e) { System.out.println("Invalid account number."); return; }
        if (receiver <= 0 || receiver == sender) {
            System.out.println("Choose a different, valid recipient.");
            return;
        }
        BigDecimal amount = readAmount();
        if (amount == null) return;
        change(sender, receiver, amount, readPin(), true);
    }

    private void change(long account, long receiver, BigDecimal amount, String pin, boolean debit)
            throws SQLException {
        if (account <= 0) { System.out.println("Invalid account."); return; }
        connection.setAutoCommit(false);
        try {
            if (!authenticate(account, pin)) {
                connection.rollback();
                System.out.println("Invalid account or PIN.");
                return;
            }

            String sql = debit
                    ? "UPDATE Accounts SET balance=balance-? WHERE account_number=? AND balance>=?"
                    : "UPDATE Accounts SET balance=balance+? WHERE account_number=?";
            try (PreparedStatement update = connection.prepareStatement(sql)) {
                update.setBigDecimal(1, amount);
                update.setLong(2, account);
                if (debit) update.setBigDecimal(3, amount);
                if (update.executeUpdate() != 1) {
                    connection.rollback();
                    System.out.println("Insufficient balance or transaction failed.");
                    return;
                }
            }
            if (receiver != 0) {
                try (PreparedStatement credit = connection.prepareStatement(
                        "UPDATE Accounts SET balance=balance+? WHERE account_number=?")) {
                    credit.setBigDecimal(1, amount);
                    credit.setLong(2, receiver);
                    if (credit.executeUpdate() != 1) {
                        connection.rollback();
                        System.out.println("Recipient not found. Transfer rolled back.");
                        return;
                    }
                }
            }
            connection.commit();
            System.out.println("Transaction successful: Rs. " + amount);
        } catch (SQLException | RuntimeException e) {
            connection.rollback();
            System.out.println("Transaction failed and was rolled back.");
        } finally {
            connection.setAutoCommit(true);
        }
    }

    /** Called inside a transaction; SELECT FOR UPDATE keeps the PIN and balance row consistent. */
    private boolean authenticate(long account, String pin) throws SQLException {
        String stored;
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT security_pin FROM Accounts WHERE account_number=? FOR UPDATE")) {
            statement.setLong(1, account);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) return false;
                stored = result.getString("security_pin");
            }
        }
        if (!CredentialHasher.verify(pin, stored)) return false;
        if (CredentialHasher.isLegacy(stored)) {
            try (PreparedStatement update = connection.prepareStatement(
                    "UPDATE Accounts SET security_pin=? WHERE account_number=?")) {
                update.setString(1, CredentialHasher.hash(pin));
                update.setLong(2, account);
                if (update.executeUpdate() != 1) return false;
            }
        }
        return true;
    }

    public void getBalance(long account) {
        scanner.nextLine();
        String pin = readPin();
        try {
            connection.setAutoCommit(false);
            try {
                if (!authenticate(account, pin)) {
                    connection.rollback();
                    System.out.println("Invalid account or PIN.");
                    return;
                }
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT balance FROM Accounts WHERE account_number=?")) {
                    statement.setLong(1, account);
                    try (ResultSet result = statement.executeQuery()) {
                        if (result.next()) System.out.println("Balance: " + result.getBigDecimal("balance"));
                    }
                }
                connection.commit();
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                System.out.println("Unable to retrieve balance.");
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException e) {
            System.out.println("Database unavailable.");
        }
    }
}
