package nbp.currency.converter.provider.xml;

import jakarta.xml.bind.annotation.adapters.XmlAdapter;
import java.math.BigDecimal;

/**
 * NBP writes rates with a decimal comma ("4,1031"), which BigDecimal does not accept.
 */
final class CommaDecimalAdapter extends XmlAdapter<String, BigDecimal> {

    @Override
    public BigDecimal unmarshal(String value) {
        return new BigDecimal(value.trim().replace(',', '.'));
    }

    @Override
    public String marshal(BigDecimal value) {
        return value.toPlainString().replace('.', ',');
    }
}
