package nbp.currency.converter.model;

import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;

final class CurrencyIterator implements Iterator<Currency> {

    private final List<Currency> currencies;
    private int position;

    CurrencyIterator(List<Currency> currencies) {
        this.currencies = currencies;
    }

    @Override
    public boolean hasNext() {
        return position < currencies.size();
    }

    @Override
    public Currency next() {
        if (!hasNext()) {
            throw new NoSuchElementException("No more currencies in the table");
        }
        return currencies.get(position++);
    }
}