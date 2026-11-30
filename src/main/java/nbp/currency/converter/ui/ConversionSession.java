package nbp.currency.converter.ui;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.function.Consumer;
import nbp.currency.converter.conversion.CurrencyConverter;
import nbp.currency.converter.model.Currency;
import nbp.currency.converter.model.ExchangeRateTable;
import nbp.currency.converter.service.RateTableObserver;

/**
 * Context of the state pattern: keeps the current step of the conversation and what the user
 * has chosen so far. It does not know the rules of any step; it only passes input to the current one.
 */
public final class ConversionSession implements RateTableObserver {

    private final CurrencyConverter converter;
    private final Consumer<String> output;

    private ExchangeRateTable table;
    private ConversionState state;
    private Currency source;
    private BigDecimal amount;
    private Currency target;
    private boolean finished;

    public ConversionSession(CurrencyConverter converter, Consumer<String> output) {
        this.converter = Objects.requireNonNull(converter, "converter");
        this.output = Objects.requireNonNull(output, "output");
    }

    /** A new table makes earlier choices stale, so the conversation starts again from the first step. */
    @Override
    public void onTableUpdated(ExchangeRateTable table) {
        this.table = Objects.requireNonNull(table, "table");
        show("Exchange rates: NBP table " + table.number() + " of " + table.publicationDate());
        restart();
    }

    public String prompt() {
        return currentState().prompt(this);
    }

    public void handle(String input) {
        String text = input == null ? "" : input.trim();
        currentState().handle(this, text);
    }

    public boolean isFinished() {
        return finished;
    }

    // Everything below is for the states only, hence package-private.

    void changeState(ConversionState next) {
        state = next;
        next.enter(this);
    }

    void restart() {
        source = null;
        amount = null;
        target = null;
        changeState(new SelectSourceState());
    }

    void finish() {
        finished = true;
    }

    void show(String message) {
        output.accept(message);
    }

    void chooseSource(Currency source) {
        this.source = source;
    }

    void chooseAmount(BigDecimal amount) {
        this.amount = amount;
    }

    void chooseTarget(Currency target) {
        this.target = target;
    }

    ConversionState state() {
        return state;
    }

    ExchangeRateTable table() {
        return table;
    }

    CurrencyConverter converter() {
        return converter;
    }

    Currency source() {
        return source;
    }

    BigDecimal amount() {
        return amount;
    }

    Currency target() {
        return target;
    }

    private ConversionState currentState() {
        if (state == null) {
            throw new IllegalStateException("Exchange-rate table has not been loaded yet");
        }
        if (finished) {
            throw new IllegalStateException("The conversation has already ended");
        }
        return state;
    }
}
