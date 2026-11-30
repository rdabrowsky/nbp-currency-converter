package nbp.currency.converter.provider.xml;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import java.util.ArrayList;
import java.util.List;

/**
 * Mirrors the {@code <tabela_kursow>} root element of the NBP file.
 */
@XmlRootElement(name = "tabela_kursow")
@XmlAccessorType(XmlAccessType.FIELD)
final class TableDto {

    @XmlElement(name = "numer_tabeli")
    String number;

    @XmlElement(name = "data_publikacji")
    String publicationDate;

    @XmlElement(name = "pozycja")
    List<PositionDto> positions = new ArrayList<>();
}
