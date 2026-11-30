package nbp.currency.converter.input;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.regex.Pattern;

/**
 * One definition of a valid amount, shared by the console conversation and the window.
 */
public final class AmountParser {

    /** Digits with an optional fraction of 1-2 digits: no sign, no spaces, no exponent. */
    private static final Pattern AMOUNT = Pattern.compile("[0-9]+(\\.[0-9]{1,2})?");
    private static final int MONEY_SCALE = 2;

    private AmountParser() {
    }

    public static BigDecimal parse(String input) throws InvalidAmountException {
        String text = input == null ? "" : input.trim();
        if (text.isEmpty()) {
            throw new InvalidAmountException("Amount cannot be empty.");
        }
        String normalized = text.replace(',', '.');
        if (!AMOUNT.matcher(normalized).matches()) {
            throw new InvalidAmountException(
                    "Enter a positive number with at most 2 decimal places, e.g. 100 or 99,50.");
        }
        BigDecimal amount = new BigDecimal(normalized);
        if (amount.signum() == 0) {
            throw new InvalidAmountException("Amount must be greater than zero.");
        }
        return amount.setScale(MONEY_SCALE, RoundingMode.UNNECESSARY);
    }
}
