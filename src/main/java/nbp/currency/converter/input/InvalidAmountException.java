package nbp.currency.converter.input;

/**
 * The text given by the user is not a valid amount of money; the message tells the user why.
 */
public class InvalidAmountException extends Exception {

    public InvalidAmountException(String message) {
        super(message);
    }
}
