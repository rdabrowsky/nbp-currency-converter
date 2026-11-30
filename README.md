# NBP Currency Converter

Converts any amount from any currency to any other currency, using the average
exchange-rate table published by the National Bank of Poland (NBP).

University project for the Object-Oriented Programming course (lab 1 – the object
paradigm). The goal was to decompose the problem, follow the SOLID principles and
use four design patterns: **strategy**, **state**, **observer** and **iterator**.

## Features

- Downloads the current NBP table A on every start
- Falls back to a local copy of the table when NBP cannot be reached
- Window with a form (default) and a console mode
- Exact arithmetic on `BigDecimal`, results rounded half-up to 2 decimal places
- Invalid input cannot be entered, or is rejected with a clear message

## Requirements

- JDK 21 or newer, with `JAVA_HOME` pointing to it
- Maven is not needed: the project ships with the Maven wrapper

## Running

On Windows use `.\mvnw.cmd`, on Linux and macOS use `./mvnw`.

```powershell
# window
.\mvnw.cmd -q compile exec:java

# console
.\mvnw.cmd -q compile exec:java "-Dexec.args=--console"

# window, with your own backup file
.\mvnw.cmd -q compile exec:java "-Dexec.args=path\to\lasta.xml"
```

Usage: `nbp-currency-converter [--console] [backup-file.xml]`

On a machine without a display the program switches to console mode on its own.

The jar built by `mvnw package` does not bundle its dependencies, so
`java -jar` will not work. Run the program through Maven or from an IDE.

### Console session

```text
NBP Currency Converter
Exchange rates: NBP table 232/A/NBP/2026 of 2026-11-30
  PLN  złoty
  THB  bat (Tajlandia)
  USD  dolar amerykański
  ...
Source currency code: eur
Amount in EUR: 100
Target currency code: pln
100.00 EUR = 447.32 PLN
Convert another amount? [y/n]: n
```

## Where the rates come from

| Source      | Details                                                                |
|-------------|------------------------------------------------------------------------|
| NBP server  | `https://static.nbp.pl/dane/kursy/xml/lasta.xml`                       |
| Backup file | `lasta.xml` in the working directory, or the path given as an argument |

The address from the assignment (`https://www.nbp.pl/kursy/xml/lasta.xml`) now
redirects to the NBP home page; the same file lives under the address above.

The backup file is not part of the repository. To prepare one, save a copy of the
table:

```powershell
curl.exe -o lasta.xml https://static.nbp.pl/dane/kursy/xml/lasta.xml
```

The table quotes every currency in PLN, so PLN itself is not listed there. The
program adds it with a rate of 1.

## How the conversion works

Each table entry has an average rate in PLN and a unit (1, 100 or 10000) that the
rate applies to. The result is computed with a single division:

```text
result = amount × sourceRate × targetUnit / (sourceUnit × targetRate)
```

## Input validation

**Window**

- Currencies are chosen from non-editable lists filled from the table
- The amount field accepts only digits and one decimal separator with at most
  2 decimal places; other characters cannot be typed
- The form stays disabled until the rates are loaded

**Console**

- A currency code must be exactly 3 letters and must exist in the table
- An amount must be a positive number with at most 2 decimal places
  (`100`, `99.50` or `99,50`)
- A wrong answer repeats the question instead of ending the program

Both modes share one amount rule, implemented in `AmountParser`.

## Design patterns

| Pattern  | Where                                                                                                           | Purpose                                                                                             |
|----------|-----------------------------------------------------------------------------------------------------------------|-----------------------------------------------------------------------------------------------------|
| Strategy | `ExchangeRateProvider` with `NbpHttpRateProvider` and `FileRateProvider`                                        | The source of the table can be swapped at runtime, which is how the fallback works                  |
| Observer | `ExchangeRateService` notifies `RateTableObserver`s: `CurrencyConverter`, `ConversionSession`, `ConverterPanel` | Everything that depends on the table learns about a new one without the service knowing who listens |
| State    | `ConversionSession` with `SelectSourceState`, `EnterAmountState`, `SelectTargetState`, `ShowResultState`        | Each step of the console dialogue validates its own input and decides what comes next               |
| Iterator | `ExchangeRateTable` implements `Iterable<Currency>` using `CurrencyIterator`                                    | Currencies can be walked through without exposing how the table stores them                         |

## Project structure

```text
src/main/java/nbp/currency/converter
├── Main.java        composition root, chooses window or console mode
├── model            Currency, ExchangeRateTable, CurrencyIterator
├── conversion       CurrencyConverter
├── provider         rate providers (strategy)
│   └── xml          NBP XML parsing (JAXB)
├── service          ExchangeRateService, RateTableObserver (observer)
├── input            AmountParser, shared amount validation
├── ui               console dialogue (state)
└── gui              Swing form
```

## Tests

```powershell
.\mvnw.cmd test
```

The tests use JUnit 5 and do not need a network connection or a display: the HTTP
provider is tested against a local server, and the form is tested headless.

## Built with

Java 21, Maven, Swing, JAXB, JUnit 5