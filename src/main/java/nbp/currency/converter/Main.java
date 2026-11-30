package nbp.currency.converter;

import nbp.currency.converter.model.Currency;
import nbp.currency.converter.model.ExchangeRateTable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class Main {

    public static void main(String[] args) {

        ExchangeRateTable table = new ExchangeRateTable(
                "232/A/NBP/2026",
                LocalDate.of(2026, 11, 30),
                List.of(
                        new Currency("USD", "dolar amerykański", 1, new BigDecimal("4.1031")),
                        new Currency("EUR", "euro", 1, new BigDecimal("4.4732"))));

        for (Currency currency : table) {
            System.out.println(currency.code() + " " + currency.averageRate());
        }
    }
}
