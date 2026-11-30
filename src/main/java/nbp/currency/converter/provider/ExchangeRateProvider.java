package nbp.currency.converter.provider;

import nbp.currency.converter.model.ExchangeRateTable;

/**
 * Strategy: one way of obtaining an exchange-rate table.
 */
public interface ExchangeRateProvider {

    ExchangeRateTable fetch() throws RateProviderException;
}
