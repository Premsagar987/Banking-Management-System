import java.math.BigDecimal;
import java.math.RoundingMode;

/** Exact currency arithmetic matching the database DECIMAL(18,2) column. */
final class Money {
    private static final BigDecimal MAX = new BigDecimal("9999999999999999.99");
    private Money() {}

    static BigDecimal parse(String input, boolean allowZero) {
        if (input == null || !input.trim().matches("[0-9]{1,16}(\\.[0-9]{1,2})?"))
            throw new IllegalArgumentException("Enter a valid amount with at most two decimal places.");
        BigDecimal amount = new BigDecimal(input.trim()).setScale(2, RoundingMode.UNNECESSARY);
        if (amount.signum() < 0 || (!allowZero && amount.signum() == 0) || amount.compareTo(MAX) > 0)
            throw new IllegalArgumentException("Amount is outside the allowed range.");
        return amount;
    }
}
