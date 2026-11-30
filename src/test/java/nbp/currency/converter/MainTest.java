package nbp.currency.converter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import nbp.currency.converter.model.Currency;
import nbp.currency.converter.model.ExchangeRateTable;
import nbp.currency.converter.provider.ExchangeRateProvider;
import nbp.currency.converter.provider.RateProviderException;
import org.junit.jupiter.api.Test;

/**
 * Runs the whole program with scripted keyboard input and fake rate providers.
 */
class MainTest {

    private static final ExchangeRateTable TABLE = new ExchangeRateTable(
            "232/A/NBP/2026",
            LocalDate.of(2026, 11, 30),
            List.of(
                    new Currency("PLN", "złoty", 1, BigDecimal.ONE),
                    new Currency("USD", "dolar amerykański", 1, new BigDecimal("4.1031")),
                    new Currency("EUR", "euro", 1, new BigDecimal("4.4732"))));

    private static final ExchangeRateProvider WORKING = () -> TABLE;
    private static final ExchangeRateProvider OFFLINE = () -> {
        throw new RateProviderException("no network");
    };
    private static final ExchangeRateProvider UNUSED = () -> {
        throw new AssertionError("this provider must not be used");
    };

    private final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    private final PrintStream output = new PrintStream(bytes, true, StandardCharsets.UTF_8);

    @Test
    void convertsWithRatesFromPrimaryProvider() {
        Main.run(WORKING, UNUSED, keyboard("eur", "100", "pln", "n"), output);

        assertTrue(printed().contains("NBP table 232/A/NBP/2026 of 2026-11-30"));
        assertTrue(printed().contains("100.00 EUR = 447.32 PLN"));
        assertFalse(printed().contains("backup"));
    }

    @Test
    void fallsBackToBackupProviderWhenPrimaryFails() {
        Main.run(OFFLINE, WORKING, keyboard("eur", "100", "pln", "n"), output);

        assertTrue(printed().contains("Could not download rates from NBP: no network"));
        assertTrue(printed().contains("100.00 EUR = 447.32 PLN"));
    }

    @Test
    void stopsWithoutAskingAnythingWhenNoRatesAreAvailable() {
        Main.run(OFFLINE, OFFLINE, keyboard("eur", "100", "pln", "n"), output);

        assertTrue(printed().contains("Could not read the backup file either: no network"));
        assertFalse(printed().contains("Source currency code"));
    }

    @Test
    void repeatsQuestionUntilAnswerIsValid() {
        Main.run(WORKING, UNUSED, keyboard("euro", "", "eur", "-1", "abc", "100", "xxx", "pln", "maybe", "n"), output);

        assertTrue(printed().contains("A currency code is exactly 3 letters, e.g. EUR."));
        assertTrue(printed().contains("Currency code cannot be empty."));
        assertTrue(printed().contains("Enter a positive number with at most 2 decimal places"));
        assertTrue(printed().contains("Currency XXX is not in the NBP table."));
        assertTrue(printed().contains("Please answer y (yes) or n (no)."));
        assertTrue(printed().contains("100.00 EUR = 447.32 PLN"));
    }

    @Test
    void handlesSeveralConversionsInOneRun() {
        Main.run(WORKING, UNUSED, keyboard("eur", "100", "pln", "y", "pln", "41,03", "usd", "n"), output);

        assertTrue(printed().contains("100.00 EUR = 447.32 PLN"));
        assertTrue(printed().contains("41.03 PLN = 10.00 USD"));
    }

    @Test
    void endsQuietlyWhenInputEndsInTheMiddle() {
        Main.run(WORKING, UNUSED, keyboard("eur"), output);

        assertTrue(printed().endsWith("Amount in EUR: " + System.lineSeparator()));
    }

    @Test
    void opensWindowAndUsesDefaultBackupFileWithoutArguments() {
        Main.Options options = Main.parseArguments(new String[0]);

        assertFalse(options.console());
        assertEquals(Path.of("lasta.xml"), options.backupFile());
    }

    @Test
    void readsConsoleFlagAndBackupFileInAnyOrder() {
        Main.Options flagFirst = Main.parseArguments(new String[] {"--console", "rates.xml"});
        Main.Options fileFirst = Main.parseArguments(new String[] {"rates.xml", "--console"});

        assertTrue(flagFirst.console());
        assertEquals(Path.of("rates.xml"), flagFirst.backupFile());
        assertEquals(flagFirst, fileFirst);
    }

    @Test
    void rejectsArgumentsItDoesNotUnderstand() {
        assertThrows(IllegalArgumentException.class, () -> Main.parseArguments(new String[] {"--gui"}));
        assertThrows(IllegalArgumentException.class, () -> Main.parseArguments(new String[] {"a.xml", "b.xml"}));
        assertThrows(IllegalArgumentException.class, () -> Main.parseArguments(new String[] {"bad\u0000name.xml"}));
    }

    private static BufferedReader keyboard(String... lines) {
        return new BufferedReader(new StringReader(String.join("\n", lines) + "\n"));
    }

    private String printed() {
        return bytes.toString(StandardCharsets.UTF_8);
    }
}
