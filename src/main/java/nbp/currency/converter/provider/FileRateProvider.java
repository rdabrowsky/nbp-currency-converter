package nbp.currency.converter.provider;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import nbp.currency.converter.model.ExchangeRateTable;
import nbp.currency.converter.provider.xml.NbpXmlParser;

/**
 * Strategy that reads a table saved earlier in a local file, for work without a network connection.
 */
public final class FileRateProvider implements ExchangeRateProvider {

    private final Path file;
    private final NbpXmlParser parser = new NbpXmlParser();

    public FileRateProvider(Path file) {
        this.file = Objects.requireNonNull(file, "file");
    }

    @Override
    public ExchangeRateTable fetch() throws RateProviderException {
        try (InputStream xml = Files.newInputStream(file)) {
            return parser.parse(xml);
        } catch (IOException e) {
            throw new RateProviderException("Cannot read exchange-rate file: " + file, e);
        }
    }
}
