package nbp.currency.converter.provider.xml;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import nbp.currency.converter.model.Currency;
import nbp.currency.converter.model.ExchangeRateTable;
import nbp.currency.converter.provider.RateProviderException;
import org.junit.jupiter.api.Test;

class NbpXmlParserTest {

    private final NbpXmlParser parser = new NbpXmlParser();

    @Test
    void readsTableHeaderFromRealNbpFile() throws Exception {
        ExchangeRateTable table = parseSample();

        assertEquals("232/A/NBP/2026", table.number());
        assertEquals(LocalDate.of(2026, 11, 30), table.publicationDate());
    }

    @Test
    void readsAllCurrenciesAndAddsPln() throws Exception {
        ExchangeRateTable table = parseSample();

        assertEquals(33, table.size());
        assertEquals(new Currency("PLN", "złoty", 1, BigDecimal.ONE), table.findByCode("PLN").orElseThrow());
    }

    @Test
    void readsRateWrittenWithDecimalComma() throws Exception {
        Currency usd = parseSample().findByCode("USD").orElseThrow();

        assertEquals(new BigDecimal("4.1031"), usd.averageRate());
        assertEquals(1, usd.unit());
    }

    @Test
    void readsUnitOtherThanOne() throws Exception {
        ExchangeRateTable table = parseSample();

        assertEquals(100, table.findByCode("HUF").orElseThrow().unit());
        assertEquals(new BigDecimal("1.2082"), table.findByCode("HUF").orElseThrow().averageRate());
        assertEquals(10000, table.findByCode("IDR").orElseThrow().unit());
    }

    @Test
    void keepsPolishCharactersFromIso88592File() throws Exception {
        ExchangeRateTable table = parseSample();

        assertEquals("dolar amerykański", table.findByCode("USD").orElseThrow().name());
        assertEquals("forint (Węgry)", table.findByCode("HUF").orElseThrow().name());
    }

    @Test
    void rejectsContentThatIsNotXml() {
        assertThrows(RateProviderException.class, () -> parser.parse(stream("<html><body>blocked")));
        assertThrows(RateProviderException.class, () -> parser.parse(stream("")));
    }

    @Test
    void rejectsXmlWithDifferentRootElement() {
        assertThrows(RateProviderException.class, () -> parser.parse(stream("<html><body/></html>")));
    }

    @Test
    void rejectsTableWithoutCurrencies() {
        String xml = """
                <tabela_kursow>
                   <numer_tabeli>1/A/NBP/2026</numer_tabeli>
                   <data_publikacji>2026-01-02</data_publikacji>
                </tabela_kursow>
                """;

        assertThrows(RateProviderException.class, () -> parser.parse(stream(xml)));
    }

    @Test
    void rejectsTableWithoutHeader() {
        assertThrows(RateProviderException.class,
                () -> parser.parse(stream(table("", position("USD", "1", "4,1031")))));
        assertThrows(RateProviderException.class,
                () -> parser.parse(stream(table(
                        "<numer_tabeli>1/A/NBP/2026</numer_tabeli>", position("USD", "1", "4,1031")))));
    }

    @Test
    void rejectsInvalidPublicationDate() {
        String header = "<numer_tabeli>1/A/NBP/2026</numer_tabeli><data_publikacji>30.11.2026</data_publikacji>";

        assertThrows(RateProviderException.class,
                () -> parser.parse(stream(table(header, position("USD", "1", "4,1031")))));
    }

    @Test
    void rejectsInvalidRate() {
        assertThrows(RateProviderException.class,
                () -> parser.parse(stream(validTable(position("USD", "1", "abc")))));
        assertThrows(RateProviderException.class,
                () -> parser.parse(stream(validTable(position("USD", "1", "0,0000")))));
    }

    @Test
    void rejectsInvalidUnit() {
        assertThrows(RateProviderException.class,
                () -> parser.parse(stream(validTable(position("USD", "abc", "4,1031")))));
        assertThrows(RateProviderException.class,
                () -> parser.parse(stream(validTable(position("USD", "0", "4,1031")))));
    }

    @Test
    void rejectsInvalidCurrencyCode() {
        assertThrows(RateProviderException.class,
                () -> parser.parse(stream(validTable(position("DOLAR", "1", "4,1031")))));
    }

    @Test
    void rejectsIncompletePosition() {
        String withoutRate = """
                <pozycja>
                   <nazwa_waluty>dolar</nazwa_waluty>
                   <przelicznik>1</przelicznik>
                   <kod_waluty>USD</kod_waluty>
                </pozycja>
                """;

        assertThrows(RateProviderException.class, () -> parser.parse(stream(validTable(withoutRate))));
    }

    @Test
    void doesNotResolveExternalEntities() {
        String xml = """
                <?xml version="1.0"?>
                <!DOCTYPE tabela_kursow [<!ENTITY secret SYSTEM "file:///C:/Windows/win.ini">]>
                <tabela_kursow>
                   <numer_tabeli>&secret;</numer_tabeli>
                   <data_publikacji>2026-01-02</data_publikacji>
                %s
                </tabela_kursow>
                """.formatted(position("USD", "1", "4,1031"));

        assertThrows(RateProviderException.class, () -> parser.parse(stream(xml)));
    }

    private ExchangeRateTable parseSample() throws IOException, RateProviderException {
        try (InputStream xml = getClass().getResourceAsStream("/lasta-sample.xml")) {
            assertNotNull(xml, "lasta-sample.xml is missing from test resources");
            return parser.parse(xml);
        }
    }

    private static String validTable(String positions) {
        return table(
                "<numer_tabeli>1/A/NBP/2026</numer_tabeli><data_publikacji>2026-01-02</data_publikacji>",
                positions);
    }

    private static String table(String header, String positions) {
        return "<tabela_kursow>" + header + positions + "</tabela_kursow>";
    }

    private static String position(String code, String unit, String rate) {
        return """
                <pozycja>
                   <nazwa_waluty>dolar</nazwa_waluty>
                   <przelicznik>%s</przelicznik>
                   <kod_waluty>%s</kod_waluty>
                   <kurs_sredni>%s</kurs_sredni>
                </pozycja>
                """.formatted(unit, code, rate);
    }

    private static InputStream stream(String content) {
        return new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
    }
}
