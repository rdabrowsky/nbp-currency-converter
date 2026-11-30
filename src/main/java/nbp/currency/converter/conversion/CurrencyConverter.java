package nbp.currency.converter.conversion;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

import nbp.currency.converter.model.Currency;
import nbp.currency.converter.model.ExchangeRateTable;
import nbp.currency.converter.service.RateTableObserver;

/**
 * Converts amounts using the newest table it has been notified about.
 */
public final class CurrencyConverter implements RateTableObserver {

    private static final int RESULT_SCALE = 2;

    /** Volatile: in the window version the table is loaded on one thread and used on another. */
    private volatile ExchangeRateTable table;

    @Override
    public void onTableUpdated(ExchangeRateTable table) {
        this.table = Objects.requireNonNull(table, "table");
    }

    public BigDecimal convert(BigDecimal amount, String sourceCode, String targetCode) {
        if (table == null) {
            throw new IllegalStateException("Exchange-rate table has not been loaded yet");
        }
        Objects.requireNonNull(amount, "amount");
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("Amount must be positive: " + amount);
        }
        Currency source = requireCurrency(sourceCode);
        Currency target = requireCurrency(targetCode);

        BigDecimal numerator = amount
                .multiply(source.averageRate())
                .multiply(BigDecimal.valueOf(target.unit()));
        BigDecimal denominator = target.averageRate()
                .multiply(BigDecimal.valueOf(source.unit()));

        return numerator.divide(denominator, RESULT_SCALE, RoundingMode.HALF_UP);
    }

    private Currency requireCurrency(String code) {
        return table.findByCode(code)
                .orElseThrow(() -> new IllegalArgumentException("Unknown currency code: " + code));
    }
}