package nbp.currency.converter.conversion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import nbp.currency.converter.model.Currency;
import nbp.currency.converter.model.ExchangeRateTable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CurrencyConverterTest {
    private final ExchangeRateTable table = new ExchangeRateTable("232/A/NBP/2026", LocalDate.of(2026, 11, 30), List.of(new Currency("PLN", "złoty", 1, BigDecimal.ONE), new Currency("USD", "dolar amerykański", 1, new BigDecimal("4.1031")), new Currency("EUR", "euro", 1, new BigDecimal("4.4732")), new Currency("HUF", "forint (Węgry)", 100, new BigDecimal("1.2082"))));
    private final CurrencyConverter converter = new CurrencyConverter();

    @BeforeEach
    void loadTable() {
        converter.onTableUpdated(table);
    }

    @Test
    void refusesToConvertBeforeAnyTableIsLoaded() {
        CurrencyConverter empty = new CurrencyConverter();

        assertThrows(IllegalStateException.class, () -> empty.convert(new BigDecimal("100"), "PLN", "EUR"));
    }

    @Test
    void usesMostRecentTable() {
        converter.onTableUpdated(new ExchangeRateTable("233/A/NBP/2026", LocalDate.of(2026, 12, 1), List.of(new Currency("PLN", "złoty", 1, BigDecimal.ONE), new Currency("EUR", "euro", 1, new BigDecimal("4.5000")))));

        assertEquals(new BigDecimal("450.00"), converter.convert(new BigDecimal("100"), "EUR", "PLN"));
    }

    @Test
    void rejectsMissingTable() {
        assertThrows(NullPointerException.class, () -> converter.onTableUpdated(null));
    }

    @Test
    void convertsFromPlnToForeignCurrency() {
        assertEquals(new BigDecimal("22.36"), converter.convert(new BigDecimal("100"), "PLN", "EUR"));
    }

    @Test
    void convertsFromForeignCurrencyToPln() {
        assertEquals(new BigDecimal("447.32"), converter.convert(new BigDecimal("100"), "EUR", "PLN"));
    }

    @Test
    void convertsBetweenTwoForeignCurrencies() {
        assertEquals(new BigDecimal("109.02"), converter.convert(new BigDecimal("100"), "EUR", "USD"));
    }

    @Test
    void respectsUnitOfSourceCurrency() {
        assertEquals(new BigDecimal("12.08"), converter.convert(new BigDecimal("1000"), "HUF", "PLN"));
    }

    @Test
    void respectsUnitOfTargetCurrency() {
        assertEquals(new BigDecimal("8276.78"), converter.convert(new BigDecimal("100"), "PLN", "HUF"));
    }

    @Test
    void sameCurrencyKeepsAmount() {
        assertEquals(new BigDecimal("123.45"), converter.convert(new BigDecimal("123.45"), "EUR", "EUR"));
    }

    @Test
    void acceptsCodesInAnyCase() {
        assertEquals(new BigDecimal("447.32"), converter.convert(new BigDecimal("100"), "eur", "pln"));
    }

    @Test
    void rejectsUnknownCurrency() {
        assertThrows(IllegalArgumentException.class, () -> converter.convert(new BigDecimal("100"), "XXX", "PLN"));
        assertThrows(IllegalArgumentException.class, () -> converter.convert(new BigDecimal("100"), "PLN", "XXX"));
    }

    @Test
    void rejectsNonPositiveAmount() {
        assertThrows(IllegalArgumentException.class, () -> converter.convert(BigDecimal.ZERO, "PLN", "EUR"));
        assertThrows(IllegalArgumentException.class, () -> converter.convert(new BigDecimal("-5"), "PLN", "EUR"));
    }

    @Test
    void rejectsMissingAmount() {
        assertThrows(NullPointerException.class, () -> converter.convert(null, "PLN", "EUR"));
    }
}