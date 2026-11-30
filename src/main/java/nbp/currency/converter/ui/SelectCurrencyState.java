package nbp.currency.converter.ui;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;
import nbp.currency.converter.model.Currency;

/**
 * Shared validation of a currency code; subclasses only say what to do with a valid currency.
 */
abstract class SelectCurrencyState implements ConversionState {

    private static final Pattern CODE = Pattern.compile("[A-Za-z]{3}");

    @Override
    public final void handle(ConversionSession session, String input) {
        if (input.isEmpty()) {
            session.show("Currency code cannot be empty.");
            return;
        }
        if (!CODE.matcher(input).matches()) {
            session.show("A currency code is exactly 3 letters, e.g. EUR.");
            return;
        }
        Optional<Currency> currency = session.table().findByCode(input);
        if (currency.isEmpty()) {
            session.show("Currency " + input.toUpperCase(Locale.ROOT) + " is not in the NBP table.");
            return;
        }
        accept(session, currency.get());
    }

    abstract void accept(ConversionSession session, Currency currency);
}
