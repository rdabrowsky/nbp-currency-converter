package nbp.currency.converter.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import nbp.currency.converter.conversion.CurrencyConverter;
import nbp.currency.converter.model.Currency;
import nbp.currency.converter.model.ExchangeRateTable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class ConversionSessionTest {

    private static final ExchangeRateTable TABLE = new ExchangeRateTable(
            "232/A/NBP/2026",
            LocalDate.of(2026, 11, 30),
            List.of(
                    new Currency("PLN", "złoty", 1, BigDecimal.ONE),
                    new Currency("USD", "dolar amerykański", 1, new BigDecimal("4.1031")),
                    new Currency("EUR", "euro", 1, new BigDecimal("4.4732")),
                    new Currency("HUF", "forint (Węgry)", 100, new BigDecimal("1.2082"))));

    private final List<String> messages = new ArrayList<>();
    private final CurrencyConverter converter = new CurrencyConverter();
    private final ConversionSession session = new ConversionSession(converter, messages::add);

    @BeforeEach
    void loadTable() {
        converter.onTableUpdated(TABLE);
        session.onTableUpdated(TABLE);
    }

    @Test
    void startsByAskingForSourceCurrency() {
        assertInstanceOf(SelectSourceState.class, session.state());
        assertEquals("Source currency code: ", session.prompt());
        assertFalse(session.isFinished());
    }

    @Test
    void listsEveryCurrencyOfTheTableAtStart() {
        String shown = String.join("\n", messages);

        assertTrue(shown.contains("232/A/NBP/2026"));
        for (Currency currency : TABLE) {
            assertTrue(shown.contains(currency.code() + "  " + currency.name()), currency.code());
        }
    }

    @Test
    void walksThroughWholeConversion() {
        session.handle("eur");
        assertInstanceOf(EnterAmountState.class, session.state());
        assertEquals("Amount in EUR: ", session.prompt());

        session.handle("100");
        assertInstanceOf(SelectTargetState.class, session.state());
        assertEquals("Target currency code: ", session.prompt());

        session.handle("pln");
        assertInstanceOf(ShowResultState.class, session.state());
        assertEquals("100.00 EUR = 447.32 PLN", lastMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "EU", "EURO", "E1R", "12A", "€€€", "EU R", "ŁÓD", "XXX", "eur;usd"})
    void invalidSourceCurrencyKeepsAskingForIt(String input) {
        int before = messages.size();

        session.handle(input);

        assertInstanceOf(SelectSourceState.class, session.state());
        assertNull(session.source());
        assertEquals(before + 1, messages.size(), "exactly one explanation expected");
    }

    @Test
    void endOfInputIsTreatedAsEmptyAnswer() {
        session.handle(null);

        assertInstanceOf(SelectSourceState.class, session.state());
        assertEquals("Currency code cannot be empty.", lastMessage());
    }

    @Test
    void explainsWhyCurrencyCodeWasRejected() {
        session.handle("EURO");
        assertEquals("A currency code is exactly 3 letters, e.g. EUR.", lastMessage());

        session.handle("xxx");
        assertEquals("Currency XXX is not in the NBP table.", lastMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "", "abc", "-5", "+5", "0", "0,00", "0.0", "1.234", "1,2,3", "1,000.50", "1 000", "1e5", "0x10",
        ".5", "5.", "5,", "NaN", "Infinity", "١٢٣", "12zł", "100 PLN"
    })
    void invalidAmountKeepsAskingForIt(String input) {
        session.handle("EUR");
        int before = messages.size();

        session.handle(input);

        assertInstanceOf(EnterAmountState.class, session.state());
        assertNull(session.amount());
        assertEquals(before + 1, messages.size(), "exactly one explanation expected");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "100     | 100.00",
        "99,50   | 99.50",
        "99.5    | 99.50",
        "0,01    | 0.01",
        "007     | 7.00",
        "1234567 | 1234567.00"
    })
    void acceptsAmountWithCommaOrDot(String input, String expected) {
        session.handle("EUR");

        session.handle(input);

        assertInstanceOf(SelectTargetState.class, session.state());
        assertEquals(new BigDecimal(expected), session.amount());
    }

    @Test
    void explainsWhyAmountWasRejected() {
        session.handle("EUR");

        session.handle("");
        assertEquals("Amount cannot be empty.", lastMessage());

        session.handle("-5");
        assertEquals("Enter a positive number with at most 2 decimal places, e.g. 100 or 99,50.", lastMessage());

        session.handle("0");
        assertEquals("Amount must be greater than zero.", lastMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "PL", "PLNN", "123", "XXX"})
    void invalidTargetCurrencyKeepsAskingForIt(String input) {
        session.handle("EUR");
        session.handle("100");

        session.handle(input);

        assertInstanceOf(SelectTargetState.class, session.state());
        assertNull(session.target());
    }

    @Test
    void convertsUsingUnitOfCurrency() {
        session.handle("huf");
        session.handle("1000");
        session.handle("pln");

        assertEquals("1000.00 HUF = 12.08 PLN", lastMessage());
    }

    @Test
    void allowsSameSourceAndTargetCurrency() {
        session.handle("EUR");
        session.handle("12,34");
        session.handle("EUR");

        assertEquals("12.34 EUR = 12.34 EUR", lastMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = {"y", "Y", "yes", "t", "TAK"})
    void positiveAnswerStartsNextConversion(String answer) {
        finishOneConversion();

        session.handle(answer);

        assertInstanceOf(SelectSourceState.class, session.state());
        assertNull(session.source());
        assertNull(session.amount());
        assertNull(session.target());
        assertFalse(session.isFinished());
    }

    @ParameterizedTest
    @ValueSource(strings = {"n", "N", "no", "nie"})
    void negativeAnswerEndsConversation(String answer) {
        finishOneConversion();

        session.handle(answer);

        assertTrue(session.isFinished());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "maybe", "1", "yn", "EUR"})
    void unclearAnswerKeepsAskingWhetherToContinue(String answer) {
        finishOneConversion();

        session.handle(answer);

        assertInstanceOf(ShowResultState.class, session.state());
        assertFalse(session.isFinished());
        assertEquals("Please answer y (yes) or n (no).", lastMessage());
    }

    @Test
    void newTableRestartsConversationFromFirstStep() {
        session.handle("EUR");
        session.handle("100");

        session.onTableUpdated(TABLE);

        assertInstanceOf(SelectSourceState.class, session.state());
        assertNull(session.source());
        assertNull(session.amount());
    }

    @Test
    void cannotBeUsedBeforeTableIsLoaded() {
        ConversionSession fresh = new ConversionSession(new CurrencyConverter(), messages::add);

        assertThrows(IllegalStateException.class, fresh::prompt);
        assertThrows(IllegalStateException.class, () -> fresh.handle("EUR"));
    }

    @Test
    void cannotBeUsedAfterConversationEnded() {
        finishOneConversion();
        session.handle("n");

        assertThrows(IllegalStateException.class, session::prompt);
        assertThrows(IllegalStateException.class, () -> session.handle("EUR"));
    }

    @Test
    void rejectsMissingCollaborators() {
        assertThrows(NullPointerException.class, () -> new ConversionSession(null, messages::add));
        assertThrows(NullPointerException.class, () -> new ConversionSession(converter, null));
        assertThrows(NullPointerException.class, () -> session.onTableUpdated(null));
    }

    private void finishOneConversion() {
        session.handle("EUR");
        session.handle("100");
        session.handle("PLN");
    }

    private String lastMessage() {
        return messages.get(messages.size() - 1);
    }
}
