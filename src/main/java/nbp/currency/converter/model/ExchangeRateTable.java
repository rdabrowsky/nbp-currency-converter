package nbp.currency.converter.model;

import java.time.LocalDate;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public final class ExchangeRateTable implements Iterable<Currency> {

    private final String number;
    private final LocalDate publicationDate;
    private final List<Currency> currencies;

    public ExchangeRateTable(String number, LocalDate publicationDate, List<Currency> currencies) {
        this.number = Objects.requireNonNull(number, "number");
        this.publicationDate = Objects.requireNonNull(publicationDate, "publicationDate");
        this.currencies = List.copyOf(currencies);
    }

    public String number() {
        return number;
    }

    public LocalDate publicationDate() {
        return publicationDate;
    }

    public int size() {
        return currencies.size();
    }

    public Optional<Currency> findByCode(String code) {
        if (code == null) {
            return Optional.empty();
        }
        String normalized = code.trim().toUpperCase(Locale.ROOT);
        for (Currency currency : this) {
            if (currency.code().equals(normalized)) {
                return Optional.of(currency);
            }
        }
        return Optional.empty();
    }

    @Override
    public Iterator<Currency> iterator() {
        return new CurrencyIterator(currencies);
    }
}