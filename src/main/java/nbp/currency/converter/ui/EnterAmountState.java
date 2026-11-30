package nbp.currency.converter.ui;

import nbp.currency.converter.input.AmountParser;
import nbp.currency.converter.input.InvalidAmountException;

/**
 * Second step: asks how much of the source currency should be converted.
 */
final class EnterAmountState implements ConversionState {

    @Override
    public String prompt(ConversionSession session) {
        return "Amount in " + session.source().code() + ": ";
    }

    @Override
    public void handle(ConversionSession session, String input) {
        try {
            session.chooseAmount(AmountParser.parse(input));
        } catch (InvalidAmountException e) {
            session.show(e.getMessage());
            return;
        }
        session.changeState(new SelectTargetState());
    }
}
