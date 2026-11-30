package nbp.currency.converter.ui;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.regex.Pattern;

/**
 * Second step: asks how much of the source currency should be converted.
 */
final class EnterAmountState implements ConversionState {

    /** Digits with an optional fraction of 1-2 digits: no sign, no spaces, no exponent. */
    private static final Pattern AMOUNT = Pattern.compile("[0-9]+(\\.[0-9]{1,2})?");
    private static final int MONEY_SCALE = 2;

    @Override
    public String prompt(ConversionSession session) {
        return "Amount in " + session.source().code() + ": ";
    }

    @Override
    public void handle(ConversionSession session, String input) {
        if (input.isEmpty()) {
            session.show("Amount cannot be empty.");
            return;
        }
        String normalized = input.replace(',', '.');
        if (!AMOUNT.matcher(normalized).matches()) {
            session.show("Enter a positive number with at most 2 decimal places, e.g. 100 or 99,50.");
            return;
        }
        BigDecimal amount = new BigDecimal(normalized);
        if (amount.signum() == 0) {
            session.show("Amount must be greater than zero.");
            return;
        }
        session.chooseAmount(amount.setScale(MONEY_SCALE, RoundingMode.UNNECESSARY));
        session.changeState(new SelectTargetState());
    }
}
