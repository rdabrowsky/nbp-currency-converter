package nbp.currency.converter.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import nbp.currency.converter.model.ExchangeRateTable;
import nbp.currency.converter.provider.ExchangeRateProvider;
import nbp.currency.converter.provider.RateProviderException;

/**
 * Subject of the observer pattern: loads a table through the current provider and tells the observers.
 */
public final class ExchangeRateService {

    private final List<RateTableObserver> observers = new ArrayList<>();
    private ExchangeRateProvider provider;

    public ExchangeRateService(ExchangeRateProvider provider) {
        this.provider = Objects.requireNonNull(provider, "provider");
    }

    /** Swaps the strategy while the program runs, e.g. from the NBP website to a local file. */
    public void setProvider(ExchangeRateProvider provider) {
        this.provider = Objects.requireNonNull(provider, "provider");
    }

    public void addObserver(RateTableObserver observer) {
        Objects.requireNonNull(observer, "observer");
        if (!observers.contains(observer)) {
            observers.add(observer);
        }
    }

    public void removeObserver(RateTableObserver observer) {
        observers.remove(observer);
    }

    /** Loads a table; when loading fails nobody is notified and observers keep the previous table. */
    public void refresh() throws RateProviderException {
        ExchangeRateTable table = provider.fetch();
        // Iterate over a copy, so an observer may unsubscribe while it is being notified.
        for (RateTableObserver observer : List.copyOf(observers)) {
            observer.onTableUpdated(table);
        }
    }
}
