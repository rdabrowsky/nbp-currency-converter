package nbp.currency.converter.provider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import nbp.currency.converter.model.ExchangeRateTable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Runs against a local HTTP server, so the tests need no internet connection.
 */
class NbpHttpRateProviderTest {

    private HttpServer server;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void downloadsAndParsesTable() throws Exception {
        respondWith("/lasta.xml", 200, sampleTable());

        ExchangeRateTable table = new NbpHttpRateProvider(uri("/lasta.xml")).fetch();

        assertEquals("232/A/NBP/2026", table.number());
        assertEquals(33, table.size());
        assertEquals("dolar amerykański", table.findByCode("USD").orElseThrow().name());
    }

    @Test
    void rejectsErrorStatus() {
        respondWith("/missing.xml", 404, "Not found".getBytes(StandardCharsets.UTF_8));

        assertThrows(RateProviderException.class, () -> new NbpHttpRateProvider(uri("/missing.xml")).fetch());
    }

    @Test
    void rejectsErrorStatusEvenWithValidBody() throws Exception {
        respondWith("/broken.xml", 503, sampleTable());

        assertThrows(RateProviderException.class, () -> new NbpHttpRateProvider(uri("/broken.xml")).fetch());
    }

    @Test
    void doesNotFollowRedirects() {
        server.createContext("/moved.xml", exchange -> {
            exchange.getResponseHeaders().add("Location", uri("/lasta.xml").toString());
            exchange.sendResponseHeaders(301, -1);
            exchange.close();
        });

        assertThrows(RateProviderException.class, () -> new NbpHttpRateProvider(uri("/moved.xml")).fetch());
    }

    @Test
    void rejectsPageThatIsNotATable() {
        respondWith("/page.html", 200, "<html><body>blocked</body></html>".getBytes(StandardCharsets.UTF_8));

        assertThrows(RateProviderException.class, () -> new NbpHttpRateProvider(uri("/page.html")).fetch());
    }

    @Test
    void reportsUnreachableServer() {
        URI address = uri("/lasta.xml");
        server.stop(0);

        assertThrows(RateProviderException.class, () -> new NbpHttpRateProvider(address).fetch());
    }

    private void respondWith(String path, int status, byte[] body) {
        server.createContext(path, exchange -> {
            exchange.sendResponseHeaders(status, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
    }

    private URI uri(String path) {
        return URI.create("http://127.0.0.1:" + server.getAddress().getPort() + path);
    }

    private byte[] sampleTable() throws IOException {
        try (InputStream xml = getClass().getResourceAsStream("/lasta-sample.xml")) {
            assertNotNull(xml, "lasta-sample.xml is missing from test resources");
            return xml.readAllBytes();
        }
    }
}
