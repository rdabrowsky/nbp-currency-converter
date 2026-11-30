package nbp.currency.converter.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import nbp.currency.converter.conversion.CurrencyConverter;
import nbp.currency.converter.model.Currency;
import nbp.currency.converter.model.ExchangeRateTable;
import nbp.currency.converter.provider.ExchangeRateProvider;
import nbp.currency.converter.provider.RateProviderException;
import org.junit.jupiter.api.Test;

class ExchangeRateServiceTest {

    private static final ExchangeRateTable MONDAY = table("232/A/NBP/2026", "4.4732");
    private static final ExchangeRateTable TUESDAY = table("233/A/NBP/2026", "4.5000");

    private final List<ExchangeRateTable> received = new ArrayList<>();

    @Test
    void notifiesEveryObserverWithLoadedTable() throws Exception {
        List<ExchangeRateTable> receivedBySecond = new ArrayList<>();
        ExchangeRateService service = new ExchangeRateService(() -> MONDAY);
        service.addObserver(received::add);
        service.addObserver(receivedBySecond::add);

        service.refresh();

        assertEquals(List.of(MONDAY), received);
        assertEquals(List.of(MONDAY), receivedBySecond);
    }

    @Test
    void removedObserverIsNoLongerNotified() throws Exception {
        RateTableObserver observer = received::add;
        ExchangeRateService service = new ExchangeRateService(() -> MONDAY);
        service.addObserver(observer);
        service.refresh();

        service.removeObserver(observer);
        service.refresh();

        assertEquals(1, received.size());
    }

    @Test
    void observerAddedTwiceIsNotifiedOnce() throws Exception {
        RateTableObserver observer = received::add;
        ExchangeRateService service = new ExchangeRateService(() -> MONDAY);
        service.addObserver(observer);
        service.addObserver(observer);

        service.refresh();

        assertEquals(1, received.size());
    }

    @Test
    void failedRefreshNotifiesNobody() {
        ExchangeRateProvider offline = () -> {
            throw new RateProviderException("no network");
        };
        ExchangeRateService service = new ExchangeRateService(offline);
        service.addObserver(received::add);

        assertThrows(RateProviderException.class, service::refresh);
        assertTrue(received.isEmpty());
    }

    @Test
    void usesProviderSetAfterConstruction() throws Exception {
        ExchangeRateService service = new ExchangeRateService(() -> MONDAY);
        service.addObserver(received::add);
        service.refresh();

        service.setProvider(() -> TUESDAY);
        service.refresh();

        assertEquals(List.of(MONDAY, TUESDAY), received);
    }

    @Test
    void observerMayUnsubscribeWhileBeingNotified() throws Exception {
        ExchangeRateService service = new ExchangeRateService(() -> MONDAY);
        RateTableObserver oneShot = new RateTableObserver() {
            @Override
            public void onTableUpdated(ExchangeRateTable table) {
                received.add(table);
                service.removeObserver(this);
            }
        };
        service.addObserver(oneShot);

        service.refresh();
        service.refresh();

        assertEquals(1, received.size());
    }

    @Test
    void converterFollowsTablesPublishedByService() throws Exception {
        CurrencyConverter converter = new CurrencyConverter();
        ExchangeRateService service = new ExchangeRateService(() -> MONDAY);
        service.addObserver(converter);

        service.refresh();
        assertEquals(new BigDecimal("447.32"), converter.convert(new BigDecimal("100"), "EUR", "PLN"));

        service.setProvider(() -> TUESDAY);
        service.refresh();
        assertEquals(new BigDecimal("450.00"), converter.convert(new BigDecimal("100"), "EUR", "PLN"));
    }

    @Test
    void rejectsMissingProviderAndObserver() {
        ExchangeRateService service = new ExchangeRateService(() -> MONDAY);

        assertThrows(NullPointerException.class, () -> new ExchangeRateService(null));
        assertThrows(NullPointerException.class, () -> service.setProvider(null));
        assertThrows(NullPointerException.class, () -> service.addObserver(null));
    }

    private static ExchangeRateTable table(String number, String euroRate) {
        return new ExchangeRateTable(
                number,
                LocalDate.of(2026, 11, 30),
                List.of(
                        new Currency("PLN", "złoty", 1, BigDecimal.ONE),
                        new Currency("EUR", "euro", 1, new BigDecimal(euroRate))));
    }
}
