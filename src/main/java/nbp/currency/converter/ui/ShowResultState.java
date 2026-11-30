package nbp.currency.converter.ui;

import java.math.BigDecimal;
import java.util.Locale;

/**
 * Last step: shows the result and asks whether to convert another amount.
 */
final class ShowResultState implements ConversionState {

    @Override
    public void enter(ConversionSession session) {
        String sourceCode = session.source().code();
        String targetCode = session.target().code();
        BigDecimal result = session.converter().convert(session.amount(), sourceCode, targetCode);

        session.show(session.amount().toPlainString() + " " + sourceCode
                + " = " + result.toPlainString() + " " + targetCode);
    }

    @Override
    public String prompt(ConversionSession session) {
        return "Convert another amount? [y/n]: ";
    }

    @Override
    public void handle(ConversionSession session, String input) {
        switch (input.toLowerCase(Locale.ROOT)) {
            case "y", "yes", "t", "tak" -> session.restart();
            case "n", "no", "nie" -> session.finish();
            default -> session.show("Please answer y (yes) or n (no).");
        }
    }
}
