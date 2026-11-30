package nbp.currency.converter.provider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import nbp.currency.converter.model.ExchangeRateTable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FileRateProviderTest {

    @Test
    void readsTableFromFile() throws Exception {
        Path sample = Path.of(getClass().getResource("/lasta-sample.xml").toURI());

        ExchangeRateTable table = new FileRateProvider(sample).fetch();

        assertEquals("232/A/NBP/2026", table.number());
        assertEquals(33, table.size());
        assertEquals(new BigDecimal("4.4732"), table.findByCode("EUR").orElseThrow().averageRate());
    }

    @Test
    void reportsMissingFile(@TempDir Path directory) {
        Path missing = directory.resolve("no-such-file.xml");

        assertThrows(RateProviderException.class, () -> new FileRateProvider(missing).fetch());
    }

    @Test
    void reportsFileWithWrongContent(@TempDir Path directory) throws Exception {
        Path broken = Files.writeString(directory.resolve("broken.xml"), "this is not a rate table");

        assertThrows(RateProviderException.class, () -> new FileRateProvider(broken).fetch());
    }

    @Test
    void rejectsMissingPath() {
        assertThrows(NullPointerException.class, () -> new FileRateProvider(null));
    }
}
