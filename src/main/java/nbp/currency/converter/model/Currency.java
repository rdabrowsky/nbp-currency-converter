package nbp.currency.converter.model;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Objects;

/**
 * One row of the NBP table: averageRate is the price in PLN of `unit` units of the currency.
 */
public record Currency(String code, String name, int unit, BigDecimal averageRate) {

    public Currency {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(averageRate, "averageRate");

        code = code.trim().toUpperCase(Locale.ROOT);
        if (!code.matches("[A-Z]{3}")) {
            throw new IllegalArgumentException("Currency code must be 3 letters: " + code);
        }
        if (unit <= 0) {
            throw new IllegalArgumentException("Unit must be positive: " + unit);
        }
        if (averageRate.signum() <= 0) {
            throw new IllegalArgumentException("Average rate must be positive: " + averageRate);
        }
    }
}