package nbp.currency.converter.gui;

import java.util.regex.Pattern;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.Document;
import javax.swing.text.DocumentFilter;

/**
 * Refuses typed or pasted text that could never become an amount, so letters, signs
 * and a third decimal digit do not even appear in the field.
 */
final class AmountInputFilter extends DocumentFilter {

    /** Digits, then at most one separator followed by at most two digits. */
    private static final Pattern PARTIAL_AMOUNT = Pattern.compile("[0-9]*([.,][0-9]{0,2})?");

    @Override
    public void insertString(FilterBypass bypass, int offset, String text, AttributeSet attributes)
            throws BadLocationException {
        replace(bypass, offset, 0, text, attributes);
    }

    @Override
    public void replace(FilterBypass bypass, int offset, int length, String text, AttributeSet attributes)
            throws BadLocationException {
        Document document = bypass.getDocument();
        String current = document.getText(0, document.getLength());
        String inserted = text == null ? "" : text;
        String result = current.substring(0, offset) + inserted + current.substring(offset + length);

        if (PARTIAL_AMOUNT.matcher(result).matches()) {
            bypass.replace(offset, length, inserted, attributes);
        }
    }
}
