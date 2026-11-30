package nbp.currency.converter.provider.xml;

import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import nbp.currency.converter.model.Currency;
import nbp.currency.converter.model.ExchangeRateTable;
import nbp.currency.converter.provider.RateProviderException;

/**
 * Turns the NBP "lasta.xml" document into an {@link ExchangeRateTable}.
 */
public final class NbpXmlParser {

    /** Rates are quoted in PLN, so the table itself never lists it. */
    private static final Currency PLN = new Currency("PLN", "złoty", 1, BigDecimal.ONE);

    public ExchangeRateTable parse(InputStream xml) throws RateProviderException {
        TableDto dto = readDocument(xml);

        if (dto.number == null || dto.number.isBlank()) {
            throw new RateProviderException("NBP table has no number");
        }
        if (dto.positions.isEmpty()) {
            throw new RateProviderException("NBP table has no currencies");
        }

        List<Currency> currencies = new ArrayList<>();
        currencies.add(PLN);
        for (PositionDto position : dto.positions) {
            currencies.add(toCurrency(position));
        }
        return new ExchangeRateTable(dto.number.trim(), toDate(dto.publicationDate), currencies);
    }

    private TableDto readDocument(InputStream xml) throws RateProviderException {
        try {
            // The document comes from the network, so DTDs and external entities stay switched off.
            XMLInputFactory factory = XMLInputFactory.newFactory();
            factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
            factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);

            // Reading from a stream lets the parser honour the declared ISO-8859-2 encoding.
            XMLStreamReader reader = factory.createXMLStreamReader(xml);
            try {
                JAXBContext context = JAXBContext.newInstance(TableDto.class);
                return (TableDto) context.createUnmarshaller().unmarshal(reader);
            } finally {
                reader.close();
            }
        } catch (JAXBException | XMLStreamException e) {
            throw new RateProviderException("Cannot read NBP exchange-rate table", e);
        }
    }

    private Currency toCurrency(PositionDto position) throws RateProviderException {
        // JAXB leaves a field empty when its value is missing or cannot be converted (e.g. rate "abc").
        if (position.code == null || position.name == null || position.averageRate == null) {
            throw new RateProviderException("Missing or unreadable field in NBP currency entry: " + position.code);
        }
        try {
            return new Currency(position.code, position.name.trim(), position.unit, position.averageRate);
        } catch (IllegalArgumentException e) {
            throw new RateProviderException("Invalid currency entry in NBP table: " + position.code, e);
        }
    }

    private LocalDate toDate(String value) throws RateProviderException {
        if (value == null) {
            throw new RateProviderException("NBP table has no publication date");
        }
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException e) {
            throw new RateProviderException("Invalid publication date in NBP table: " + value, e);
        }
    }
}
