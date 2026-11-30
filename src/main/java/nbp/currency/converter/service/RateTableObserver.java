package nbp.currency.converter.service;

import nbp.currency.converter.model.ExchangeRateTable;

/**
 * Observer: anything that wants to know when a new exchange-rate table has been loaded.
 */
public interface RateTableObserver {

    void onTableUpdated(ExchangeRateTable table);
}
