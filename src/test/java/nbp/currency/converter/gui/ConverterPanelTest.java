package nbp.currency.converter.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.SwingUtilities;
import nbp.currency.converter.conversion.CurrencyConverter;
import nbp.currency.converter.model.Currency;
import nbp.currency.converter.model.ExchangeRateTable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Drives the form the way a user would: types into the field, picks from the lists, presses the button.
 * The panel is never put in a window, so the tests also run on a machine without a display.
 */
class ConverterPanelTest {

    private static final ExchangeRateTable TABLE = new ExchangeRateTable(
            "232/A/NBP/2026",
            LocalDate.of(2026, 11, 30),
            List.of(
                    new Currency("PLN", "złoty", 1, BigDecimal.ONE),
                    new Currency("USD", "dolar amerykański", 1, new BigDecimal("4.1031")),
                    new Currency("EUR", "euro", 1, new BigDecimal("4.4732")),
                    new Currency("HUF", "forint (Węgry)", 100, new BigDecimal("1.2082"))));

    private final CurrencyConverter converter = new CurrencyConverter();
    private ConverterPanel panel;

    @BeforeEach
    void createPanel() throws Exception {
        onEventThread(() -> panel = new ConverterPanel(converter));
    }

    @Test
    void nothingCanBeEnteredBeforeRatesAreLoaded() {
        assertFalse(panel.amountField.isEnabled());
        assertFalse(panel.sourceBox.isEnabled());
        assertFalse(panel.targetBox.isEnabled());
        assertFalse(panel.convertButton.isEnabled());
        assertEquals("Loading exchange rates...", panel.ratesLabel.getText());
    }

    @Test
    void offersExactlyTheCurrenciesOfTheTable() throws Exception {
        loadRates();

        assertEquals(List.of("PLN", "USD", "EUR", "HUF"), codesIn(panel.sourceBox));
        assertEquals(List.of("PLN", "USD", "EUR", "HUF"), codesIn(panel.targetBox));
        assertEquals("EUR  euro", panel.sourceBox.getItemAt(2).toString());
    }

    @Test
    void currencyCanOnlyBePickedNotTyped() throws Exception {
        loadRates();

        assertFalse(panel.sourceBox.isEditable());
        assertFalse(panel.targetBox.isEditable());
    }

    @Test
    void startsWithEuroToZlotyAndEnabledInput() throws Exception {
        loadRates();

        assertEquals("EUR", selectedCode(panel.sourceBox));
        assertEquals("PLN", selectedCode(panel.targetBox));
        assertTrue(panel.amountField.isEnabled());
        assertTrue(panel.convertButton.isEnabled());
        assertEquals("Rates: NBP table 232/A/NBP/2026 of 2026-11-30", panel.ratesLabel.getText());
    }

    @Test
    void convertsTypedAmount() throws Exception {
        loadRates();

        convert("100");

        assertEquals("100.00 EUR = 447.32 PLN", panel.resultLabel.getText());
        assertTrue(panel.errorLabel.getText().isBlank());
    }

    @Test
    void convertsBetweenPickedCurrencies() throws Exception {
        loadRates();
        onEventThread(() -> {
            select(panel.sourceBox, "HUF");
            select(panel.targetBox, "USD");
        });

        convert("1000,50");

        assertEquals("1000.50 HUF = 2.95 USD", panel.resultLabel.getText());
    }

    @ParameterizedTest
    @ValueSource(strings = {"abc", "-5", "+5", "1e5", "1 000", "12.345", "1,2,3", "1,000.50", "12zł", "١٢٣", "NaN"})
    void fieldRefusesTextThatCannotBecomeAnAmount(String text) throws Exception {
        loadRates();

        onEventThread(() -> panel.amountField.setText(text));

        assertEquals("", panel.amountField.getText());
    }

    @Test
    void fieldRefusesInvalidKeystrokesOneByOne() throws Exception {
        loadRates();

        for (char key : "1a2,-3x45.6".toCharArray()) {
            onEventThread(() -> panel.amountField.replaceSelection(String.valueOf(key)));
        }

        assertEquals("12,34", panel.amountField.getText());
    }

    @Test
    void fieldKeepsValidTextWhenInvalidTextIsPastedOverIt() throws Exception {
        loadRates();
        onEventThread(() -> panel.amountField.setText("12,50"));

        onEventThread(() -> panel.amountField.setText("twelve"));

        assertEquals("12,50", panel.amountField.getText());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "0", "0,00", ",5", "5,", "."})
    void unfinishedOrZeroAmountIsExplainedInsteadOfConverted(String text) throws Exception {
        loadRates();

        convert(text);

        assertFalse(panel.errorLabel.getText().isBlank());
        assertTrue(panel.resultLabel.getText().isBlank());
    }

    @Test
    void saysWhatIsWrongWithTheAmount() throws Exception {
        loadRates();

        convert("");
        assertEquals("Amount cannot be empty.", panel.errorLabel.getText());

        convert("0");
        assertEquals("Amount must be greater than zero.", panel.errorLabel.getText());
    }

    @Test
    void errorDisappearsAfterSuccessfulConversion() throws Exception {
        loadRates();
        convert("");

        convert("10");

        assertTrue(panel.errorLabel.getText().isBlank());
        assertEquals("10.00 EUR = 44.73 PLN", panel.resultLabel.getText());
    }

    @Test
    void showsTableDeliveredFromAnotherThread() throws Exception {
        converter.onTableUpdated(TABLE);

        panel.onTableUpdated(TABLE);
        waitForEventThread();

        assertEquals(4, panel.sourceBox.getItemCount());
        assertTrue(panel.convertButton.isEnabled());
    }

    @Test
    void collectsNoticesAboutLoading() throws Exception {
        panel.addNotice("Could not download rates from NBP: no network");
        panel.addNotice("Trying the backup file instead...");
        waitForEventThread();

        assertEquals(
                "Could not download rates from NBP: no network" + System.lineSeparator()
                        + "Trying the backup file instead...",
                panel.noticeArea.getText());
    }

    @Test
    void saysWhenRatesAreUnavailableAndKeepsInputDisabled() throws Exception {
        panel.showRatesUnavailable();
        waitForEventThread();

        assertEquals("Exchange rates are not available, so nothing can be converted.", panel.ratesLabel.getText());
        assertFalse(panel.convertButton.isEnabled());
        assertFalse(panel.amountField.isEnabled());
    }

    @Test
    void rejectsMissingCollaborators() {
        assertThrows(NullPointerException.class, () -> new ConverterPanel(null));
        assertThrows(NullPointerException.class, () -> panel.onTableUpdated(null));
    }

    private void loadRates() throws Exception {
        converter.onTableUpdated(TABLE);
        onEventThread(() -> panel.onTableUpdated(TABLE));
    }

    private void convert(String amountText) throws Exception {
        onEventThread(() -> {
            panel.amountField.setText(amountText);
            panel.convertButton.doClick(0);
        });
    }

    private static void select(JComboBox<ConverterPanel.Choice> box, String code) {
        for (int i = 0; i < box.getItemCount(); i++) {
            if (box.getItemAt(i).currency().code().equals(code)) {
                box.setSelectedIndex(i);
                return;
            }
        }
        throw new AssertionError("No such currency in the list: " + code);
    }

    private static List<String> codesIn(JComboBox<ConverterPanel.Choice> box) {
        List<String> codes = new ArrayList<>();
        for (int i = 0; i < box.getItemCount(); i++) {
            codes.add(box.getItemAt(i).currency().code());
        }
        return codes;
    }

    private static String selectedCode(JComboBox<ConverterPanel.Choice> box) {
        return ((ConverterPanel.Choice) box.getSelectedItem()).currency().code();
    }

    private static void onEventThread(Runnable action) throws Exception {
        SwingUtilities.invokeAndWait(action);
    }

    /** Lets updates queued from the test thread run before the assertions. */
    private static void waitForEventThread() throws Exception {
        SwingUtilities.invokeAndWait(() -> { });
    }
}
