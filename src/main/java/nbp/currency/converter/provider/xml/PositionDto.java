package nbp.currency.converter.provider.xml;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapter;
import java.math.BigDecimal;

/**
 * Mirrors one {@code <pozycja>} element of the NBP file.
 */
@XmlAccessorType(XmlAccessType.FIELD)
final class PositionDto {

    @XmlElement(name = "nazwa_waluty")
    String name;

    @XmlElement(name = "przelicznik")
    int unit;

    @XmlElement(name = "kod_waluty")
    String code;

    @XmlElement(name = "kurs_sredni")
    @XmlJavaTypeAdapter(CommaDecimalAdapter.class)
    BigDecimal averageRate;
}
