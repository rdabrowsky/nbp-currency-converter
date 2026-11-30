package nbp.currency.converter.input;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class AmountParserTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "100     | 100.00",
        "99,50   | 99.50",
        "99.5    | 99.50",
        "0,01    | 0.01",
        "007     | 7.00",
        "1234567 | 1234567.00"
    })
    void readsAmountWithCommaOrDot(String input, String expected) throws Exception {
        assertEquals(new BigDecimal(expected), AmountParser.parse(input));
    }

    @Test
    void ignoresSurroundingSpaces() throws Exception {
        assertEquals(new BigDecimal("12.00"), AmountParser.parse("  12  "));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "abc", "-5", "+5", "1.234", "1,2,3", "1,000.50", "1 000", "1e5", "0x10",
        ".5", "5.", "5,", "NaN", "Infinity", "١٢٣", "12zł", "100 PLN"
    })
    void rejectsTextThatIsNotAnAmount(String input) {
        InvalidAmountException problem = assertThrows(InvalidAmountException.class, () -> AmountParser.parse(input));

        assertEquals("Enter a positive number with at most 2 decimal places, e.g. 100 or 99,50.", problem.getMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "0,00", "0.0", "000"})
    void rejectsZero(String input) {
        InvalidAmountException problem = assertThrows(InvalidAmountException.class, () -> AmountParser.parse(input));

        assertEquals("Amount must be greater than zero.", problem.getMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void rejectsEmptyText(String input) {
        InvalidAmountException problem = assertThrows(InvalidAmountException.class, () -> AmountParser.parse(input));

        assertEquals("Amount cannot be empty.", problem.getMessage());
    }

    @Test
    void treatsMissingTextAsEmpty() {
        assertThrows(InvalidAmountException.class, () -> AmountParser.parse(null));
    }
}
