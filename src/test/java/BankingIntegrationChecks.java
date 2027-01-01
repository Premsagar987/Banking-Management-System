import java.math.BigDecimal;
import java.sql.*;
import java.util.Scanner;
import java.util.UUID;

/** Exercises the real JDBC operations against an isolated MySQL test database. */
public class BankingIntegrationChecks {
    private static int checks;
    private static void check(boolean condition, String name) {
        if (!condition) throw new AssertionError(name);
        checks++;
    }
    private static BigDecimal balance(Connection db, long id) throws SQLException {
        try (PreparedStatement s = db.prepareStatement("SELECT balance FROM Accounts WHERE account_number=?")) {
            s.setLong(1, id);
            try (ResultSet r = s.executeQuery()) { if (!r.next()) throw new AssertionError("Missing account"); return r.getBigDecimal(1); }
        }
    }
    private static void balanceIs(Connection db, long id, String amount) throws SQLException {
        check(balance(db,id).compareTo(new BigDecimal(amount)) == 0, "Expected balance " + amount);
    }
    private static String stored(Connection db, String sql, String email) throws SQLException {
        try (PreparedStatement s = db.prepareStatement(sql)) {
            s.setString(1,email);
            try (ResultSet r=s.executeQuery()) { if (!r.next()) throw new AssertionError("Missing fixture"); return r.getString(1); }
        }
    }
    public static void main(String[] args) throws SQLException {
        String url = System.getenv("BANK_DB_URL");
        if (url == null || !url.endsWith("/banking_system_test"))
            throw new IllegalStateException("Integration checks require the isolated banking_system_test DB.");
        String suffix = UUID.randomUUID().toString();
        String first = "first-" + suffix + "@example.test";
        String second = "second-" + suffix + "@example.test";
        try (Connection db = DriverManager.getConnection(url, System.getenv("BANK_DB_USER"), System.getenv("BANK_DB_PASSWORD"))) {
            new User(db, new Scanner("\nFirst Test\n"+first+"\nexample-password\n")).register();
            new User(db, new Scanner("\nSecond Test\n"+second+"\nexample-password\n")).register();
            check(first.equals(new User(db,new Scanner("\n"+first+"\nexample-password\n")).login()),"Login succeeds");
            check(new User(db,new Scanner("\n"+first+"\nwrong-password\n")).login()==null,"Wrong password rejected");
            String hash=stored(db,"SELECT password FROM user WHERE email=?",first);
            check(!CredentialHasher.isLegacy(hash) && CredentialHasher.verify("example-password",hash),"Password stored as a hash");

            long a=new Accounts(db,new Scanner("\nFirst Test\n100.00\n1234\n")).open_account(first);
            long b=new Accounts(db,new Scanner("\nSecond Test\n50.00\n4321\n")).open_account(second);
            check(!CredentialHasher.isLegacy(stored(db,"SELECT security_pin FROM Accounts WHERE email=?",first)),"PIN stored as a hash");
            new AccountManager(db,new Scanner("\n0.10\n1234\n")).credit_money(a);
            balanceIs(db,a,"100.10");
            new AccountManager(db,new Scanner("\n20.10\n1234\n")).debit_money(a);
            balanceIs(db,a,"80.00");
            new AccountManager(db,new Scanner("\n999.00\n1234\n")).debit_money(a);
            balanceIs(db,a,"80.00");
            new AccountManager(db,new Scanner("\n10.00\n9999\n")).debit_money(a);
            balanceIs(db,a,"80.00");
            new AccountManager(db,new Scanner("\n"+b+"\n12.34\n1234\n")).transfer_money(a);
            balanceIs(db,a,"67.66"); balanceIs(db,b,"62.34");
            new AccountManager(db,new Scanner("\n9223372036854775807\n1.00\n1234\n")).transfer_money(a);
            balanceIs(db,a,"67.66");
            new AccountManager(db,new Scanner("\n"+a+"\n1.00\n1234\n")).transfer_money(a);
            balanceIs(db,a,"67.66");
        }
        System.out.println(checks+" JDBC integration checks passed.");
    }
}
