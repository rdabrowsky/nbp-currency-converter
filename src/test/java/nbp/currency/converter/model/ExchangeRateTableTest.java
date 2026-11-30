package nbp.currency.converter.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import org.junit.jupiter.api.Test;

class ExchangeRateTableTest {

    private static final Currency USD = new Currency("USD", "dolar amerykański", 1, new BigDecimal("4.1031"));
    private static final Currency EUR = new Currency("EUR", "euro", 1, new BigDecimal("4.4732"));
    private static final Currency HUF = new Currency("HUF", "forint (Węgry)", 100, new BigDecimal("1.2082"));

    private final ExchangeRateTable table =
            new ExchangeRateTable("232/A/NBP/2026", LocalDate.of(2026, 11, 30), List.of(USD, EUR, HUF));

    @Test
    void iteratesOverAllCurrenciesInOrder() {
        List<Currency> visited = new ArrayList<>();
        for (Currency currency : table) {
            visited.add(currency);
        }

        assertEquals(List.of(USD, EUR, HUF), visited);
    }

    @Test
    void nextPastTheEndThrows() {
        Iterator<Currency> iterator = table.iterator();
        while (iterator.hasNext()) {
            iterator.next();
        }

        assertFalse(iterator.hasNext());
        assertThrows(NoSuchElementException.class, iterator::next);
    }

    @Test
    void emptyTableHasNothingToIterate() {
        ExchangeRateTable empty = new ExchangeRateTable("1/A/NBP/2026", LocalDate.of(2026, 1, 2), List.of());

        assertFalse(empty.iterator().hasNext());
        assertThrows(NoSuchElementException.class, () -> empty.iterator().next());
    }

    @Test
    void eachIteratorStartsFromTheBeginning() {
        Iterator<Currency> first = table.iterator();
        first.next();
        first.next();

        assertEquals(USD, table.iterator().next());
    }

    @Test
    void findsCurrencyByCodeIgnoringCaseAndSpaces() {
        assertEquals(Optional.of(EUR), table.findByCode("EUR"));
        assertEquals(Optional.of(EUR), table.findByCode(" eur "));
    }

    @Test
    void unknownCodeGivesEmptyResult() {
        assertTrue(table.findByCode("XXX").isEmpty());
        assertTrue(table.findByCode("").isEmpty());
        assertTrue(table.findByCode(null).isEmpty());
    }

    @Test
    void laterChangesToSourceListDoNotAffectTable() {
        List<Currency> source = new ArrayList<>(List.of(USD));
        ExchangeRateTable copy = new ExchangeRateTable("1/A/NBP/2026", LocalDate.of(2026, 1, 2), source);
        source.add(EUR);

        assertEquals(1, copy.size());
    }

    @Test
    void currencyNormalizesCode() {
        assertEquals("USD", new Currency(" usd ", "dolar amerykański", 1, BigDecimal.ONE).code());
    }

    @Test
    void currencyRejectsInvalidData() {
        assertThrows(IllegalArgumentException.class, () -> new Currency("US", "dolar", 1, BigDecimal.ONE));
        assertThrows(IllegalArgumentException.class, () -> new Currency("USD", "dolar", 0, BigDecimal.ONE));
        assertThrows(IllegalArgumentException.class, () -> new Currency("USD", "dolar", 1, BigDecimal.ZERO));
        assertThrows(NullPointerException.class, () -> new Currency("USD", "dolar", 1, null));
    }
}