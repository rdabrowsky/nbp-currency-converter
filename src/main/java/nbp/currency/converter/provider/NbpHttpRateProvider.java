package nbp.currency.converter.provider;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Objects;
import nbp.currency.converter.model.ExchangeRateTable;
import nbp.currency.converter.provider.xml.NbpXmlParser;

/**
 * Strategy that downloads the current table from the NBP website.
 */
public final class NbpHttpRateProvider implements ExchangeRateProvider {

    /** The address from the assignment (www.nbp.pl/kursy/xml/lasta.xml) now redirects to the NBP home page. */
    public static final URI DEFAULT_URI = URI.create("https://static.nbp.pl/dane/kursy/xml/lasta.xml");

    private static final Duration TIMEOUT = Duration.ofSeconds(10);
    private static final int HTTP_OK = 200;

    private final URI uri;
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
    private final NbpXmlParser parser = new NbpXmlParser();

    public NbpHttpRateProvider() {
        this(DEFAULT_URI);
    }

    public NbpHttpRateProvider(URI uri) {
        this.uri = Objects.requireNonNull(uri, "uri");
    }

    @Override
    public ExchangeRateTable fetch() throws RateProviderException {
        HttpRequest request = HttpRequest.newBuilder(uri).timeout(TIMEOUT).GET().build();
        try {
            HttpResponse<byte[]> response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() != HTTP_OK) {
                throw new RateProviderException("NBP server answered with HTTP status " + response.statusCode());
            }
            return parser.parse(new ByteArrayInputStream(response.body()));
        } catch (IOException e) {
            throw new RateProviderException("Cannot download exchange-rate table from " + uri, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RateProviderException("Download of exchange-rate table was interrupted", e);
        }
    }
}
