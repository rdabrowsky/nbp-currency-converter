package nbp.currency.converter.gui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.math.BigDecimal;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import javax.swing.text.AbstractDocument;
import nbp.currency.converter.conversion.CurrencyConverter;
import nbp.currency.converter.input.AmountParser;
import nbp.currency.converter.input.InvalidAmountException;
import nbp.currency.converter.model.Currency;
import nbp.currency.converter.model.ExchangeRateTable;
import nbp.currency.converter.service.RateTableObserver;

/**
 * The conversion form. Currencies can only be picked from lists filled from the table,
 * and the amount field accepts nothing but digits and one decimal separator.
 */
public final class ConverterPanel extends JPanel implements RateTableObserver {

    private static final Color ERROR_COLOR = new Color(0xB3261E);
    private static final String DEFAULT_SOURCE = "EUR";
    private static final String DEFAULT_TARGET = "PLN";
    /** A label with no text collapses to zero height; a space keeps its line in the layout. */
    private static final String BLANK = " ";

    final JTextField amountField = new JTextField(14);
    final JLabel errorLabel = new JLabel(BLANK);
    final JComboBox<Choice> sourceBox = new JComboBox<>();
    final JComboBox<Choice> targetBox = new JComboBox<>();
    final JButton convertButton = new JButton("Convert");
    final JLabel resultLabel = new JLabel(BLANK);
    final JLabel ratesLabel = new JLabel("Loading exchange rates...");
    final JTextArea noticeArea = new JTextArea();

    private final CurrencyConverter converter;

    /** Create and use on the event dispatch thread; the three public update methods may be called from any thread. */
    public ConverterPanel(CurrencyConverter converter) {
        this.converter = Objects.requireNonNull(converter, "converter");

        ((AbstractDocument) amountField.getDocument()).setDocumentFilter(new AmountInputFilter());
        convertButton.addActionListener(event -> convert());
        errorLabel.setForeground(ERROR_COLOR);
        resultLabel.setFont(resultLabel.getFont().deriveFont(Font.BOLD, resultLabel.getFont().getSize2D() + 5f));

        noticeArea.setEditable(false);
        noticeArea.setFocusable(false);
        noticeArea.setLineWrap(true);
        noticeArea.setWrapStyleWord(true);
        noticeArea.setOpaque(false);
        noticeArea.setFont(ratesLabel.getFont());

        layoutComponents();
        setInputEnabled(false);
    }

    /** Opens the form in its own window. Call on the event dispatch thread. */
    public void showInWindow() {
        JFrame frame = new JFrame("NBP Currency Converter");
        frame.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        frame.setContentPane(this);
        frame.getRootPane().setDefaultButton(convertButton);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    @Override
    public void onTableUpdated(ExchangeRateTable table) {
        Objects.requireNonNull(table, "table");
        onEventThread(() -> showTable(table));
    }

    /** Adds a line about loading the rates, e.g. that a backup file is being used. */
    public void addNotice(String message) {
        onEventThread(() -> {
            noticeArea.append(noticeArea.getText().isEmpty() ? message : System.lineSeparator() + message);
            fitWindowToContent();
        });
    }

    public void showRatesUnavailable() {
        onEventThread(() -> {
            ratesLabel.setText("Exchange rates are not available, so nothing can be converted.");
            setInputEnabled(false);
            fitWindowToContent();
        });
    }

    private void showTable(ExchangeRateTable table) {
        fill(sourceBox, table, DEFAULT_SOURCE);
        fill(targetBox, table, DEFAULT_TARGET);
        ratesLabel.setText("Rates: NBP table " + table.number() + " of " + table.publicationDate());
        resultLabel.setText(BLANK);
        errorLabel.setText(BLANK);
        setInputEnabled(true);
        fitWindowToContent();
    }

    private static void fill(JComboBox<Choice> box, ExchangeRateTable table, String preferredCode) {
        box.removeAllItems();
        for (Currency currency : table) {
            Choice choice = new Choice(currency);
            box.addItem(choice);
            if (currency.code().equals(preferredCode)) {
                box.setSelectedItem(choice);
            }
        }
    }

    private void convert() {
        Choice source = (Choice) sourceBox.getSelectedItem();
        Choice target = (Choice) targetBox.getSelectedItem();
        if (source == null || target == null) {
            return;
        }
        try {
            BigDecimal amount = AmountParser.parse(amountField.getText());
            String sourceCode = source.currency().code();
            String targetCode = target.currency().code();
            BigDecimal result = converter.convert(amount, sourceCode, targetCode);

            errorLabel.setText(BLANK);
            resultLabel.setText(amount.toPlainString() + " " + sourceCode
                    + " = " + result.toPlainString() + " " + targetCode);
        } catch (InvalidAmountException e) {
            resultLabel.setText(BLANK);
            errorLabel.setText(e.getMessage());
            amountField.requestFocusInWindow();
        }
        fitWindowToContent();
    }

    private void setInputEnabled(boolean enabled) {
        amountField.setEnabled(enabled);
        sourceBox.setEnabled(enabled);
        targetBox.setEnabled(enabled);
        convertButton.setEnabled(enabled);
    }

    /** Lists and messages get wider after the window was first sized; it only ever grows, never shrinks. */
    private void fitWindowToContent() {
        Window window = SwingUtilities.getWindowAncestor(this);
        if (window == null) {
            return;
        }
        Dimension needed = window.getPreferredSize();
        if (needed.width > window.getWidth() || needed.height > window.getHeight()) {
            window.setSize(Math.max(needed.width, window.getWidth()), Math.max(needed.height, window.getHeight()));
        }
    }

    private static void onEventThread(Runnable action) {
        if (SwingUtilities.isEventDispatchThread()) {
            action.run();
        } else {
            SwingUtilities.invokeLater(action);
        }
    }

    private void layoutComponents() {
        setLayout(new GridBagLayout());
        setBorder(BorderFactory.createEmptyBorder(16, 18, 14, 18));

        addField(0, "Amount", amountField);
        addBesideLabels(1, errorLabel, new Insets(0, 0, 6, 0));
        addField(2, "From", sourceBox);
        addField(3, "To", targetBox);

        GridBagConstraints button = new GridBagConstraints();
        button.gridx = 1;
        button.gridy = 4;
        button.anchor = GridBagConstraints.LINE_START;
        button.insets = new Insets(8, 0, 0, 0);
        add(convertButton, button);

        addAcross(5, resultLabel, new Insets(16, 0, 12, 0));
        addAcross(6, ratesLabel, new Insets(0, 0, 0, 0));
        addAcross(7, noticeArea, new Insets(4, 0, 0, 0));
    }

    private void addField(int row, String caption, JComponent field) {
        JLabel label = new JLabel(caption);
        label.setLabelFor(field);

        GridBagConstraints labelPlace = new GridBagConstraints();
        labelPlace.gridx = 0;
        labelPlace.gridy = row;
        labelPlace.anchor = GridBagConstraints.LINE_START;
        labelPlace.insets = new Insets(4, 0, 4, 12);
        add(label, labelPlace);

        addBesideLabels(row, field, new Insets(4, 0, 4, 0));
    }

    private void addBesideLabels(int row, JComponent component, Insets insets) {
        GridBagConstraints place = new GridBagConstraints();
        place.gridx = 1;
        place.gridy = row;
        place.weightx = 1;
        place.fill = GridBagConstraints.HORIZONTAL;
        place.insets = insets;
        add(component, place);
    }

    private void addAcross(int row, JComponent component, Insets insets) {
        GridBagConstraints place = new GridBagConstraints();
        place.gridx = 0;
        place.gridy = row;
        place.gridwidth = 2;
        place.weightx = 1;
        place.fill = GridBagConstraints.HORIZONTAL;
        place.insets = insets;
        add(component, place);
    }

    /** How a currency appears in a list. The list's type-to-select works on this text, so it starts with the code. */
    record Choice(Currency currency) {

        @Override
        public String toString() {
            return currency.code() + "  " + currency.name();
        }
    }
}
