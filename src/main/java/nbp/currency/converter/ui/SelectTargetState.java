package nbp.currency.converter.ui;

import nbp.currency.converter.model.Currency;

/**
 * Third step: asks which currency the amount should be converted to.
 */
final class SelectTargetState extends SelectCurrencyState {

    @Override
    public String prompt(ConversionSession session) {
        return "Target currency code: ";
    }

    @Override
    void accept(ConversionSession session, Currency currency) {
        session.chooseTarget(currency);
        session.changeState(new ShowResultState());
    }
}
