package nbp.currency.converter.ui;

import nbp.currency.converter.model.Currency;

/**
 * First step: lists the currencies and asks which one the user has.
 */
final class SelectSourceState extends SelectCurrencyState {

    @Override
    public void enter(ConversionSession session) {
        StringBuilder list = new StringBuilder("Available currencies:");
        for (Currency currency : session.table()) {
            list.append(System.lineSeparator())
                    .append("  ").append(currency.code())
                    .append("  ").append(currency.name());
        }
        session.show(list.toString());
    }

    @Override
    public String prompt(ConversionSession session) {
        return "Source currency code: ";
    }

    @Override
    void accept(ConversionSession session, Currency currency) {
        session.chooseSource(currency);
        session.changeState(new EnterAmountState());
    }
}
