package nbp.currency.converter.provider;

/**
 * Signals that an exchange-rate table could not be obtained: network, file or content problem.
 */
public class RateProviderException extends Exception {

    public RateProviderException(String message) {
        super(message);
    }

    public RateProviderException(String message, Throwable cause) {
        super(message, cause);
    }
}
