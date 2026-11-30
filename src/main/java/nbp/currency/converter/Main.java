package nbp.currency.converter;

import java.awt.GraphicsEnvironment;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.function.Consumer;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import nbp.currency.converter.conversion.CurrencyConverter;
import nbp.currency.converter.gui.ConverterPanel;
import nbp.currency.converter.provider.ExchangeRateProvider;
import nbp.currency.converter.provider.FileRateProvider;
import nbp.currency.converter.provider.NbpHttpRateProvider;
import nbp.currency.converter.provider.RateProviderException;
import nbp.currency.converter.service.ExchangeRateService;
import nbp.currency.converter.ui.ConversionSession;

/**
 * Composition root: the only place that knows the concrete classes and wires them together.
 * Opens a window by default; with {@code --console} it asks its questions in the terminal instead.
 */
public final class Main {

    private static final String CONSOLE_FLAG = "--console";
    private static final String USAGE = "Usage: nbp-currency-converter [--console] [backup-file.xml]";

    /** Used when NBP cannot be reached; another file can be given as a program argument. */
    private static final Path DEFAULT_BACKUP_FILE = Path.of("lasta.xml");

    private Main() {
    }

    public static void main(String[] args) {
        Options options;
        try {
            options = parseArguments(args);
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
            System.out.println(USAGE);
            return;
        }
        ExchangeRateProvider primary = new NbpHttpRateProvider();
        ExchangeRateProvider backup = new FileRateProvider(options.backupFile());

        if (options.console() || GraphicsEnvironment.isHeadless()) {
            run(primary, backup, new BufferedReader(new InputStreamReader(System.in)), System.out);
        } else {
            SwingUtilities.invokeLater(() -> openWindow(primary, backup));
        }
    }

    record Options(boolean console, Path backupFile) {
    }

    static Options parseArguments(String[] args) {
        boolean console = false;
        Path backupFile = null;
        for (String argument : args) {
            if (argument.equals(CONSOLE_FLAG)) {
                console = true;
            } else if (argument.startsWith("--")) {
                throw new IllegalArgumentException("Unknown option: " + argument);
            } else if (backupFile != null) {
                throw new IllegalArgumentException("Only one backup file can be given.");
            } else {
                try {
                    backupFile = Path.of(argument);
                } catch (InvalidPathException e) {
                    throw new IllegalArgumentException("Not a valid file path: " + argument, e);
                }
            }
        }
        return new Options(console, backupFile == null ? DEFAULT_BACKUP_FILE : backupFile);
    }

    /** Console version: a conversation driven by the state pattern. */
    static void run(ExchangeRateProvider primary, ExchangeRateProvider backup,
                    BufferedReader input, PrintStream output) {
        CurrencyConverter converter = new CurrencyConverter();
        ConversionSession session = new ConversionSession(converter, output::println);

        ExchangeRateService service = new ExchangeRateService(primary);
        service.addObserver(converter);
        service.addObserver(session);

        output.println("NBP Currency Converter");
        if (loadRates(service, backup, output::println)) {
            converse(session, input, output);
        }
    }

    /** Window version: a form. Runs on the event dispatch thread, as Swing requires. */
    private static void openWindow(ExchangeRateProvider primary, ExchangeRateProvider backup) {
        useSystemLookAndFeel();
        CurrencyConverter converter = new CurrencyConverter();
        ConverterPanel panel = new ConverterPanel(converter);

        ExchangeRateService service = new ExchangeRateService(primary);
        service.addObserver(converter);
        service.addObserver(panel);
        panel.showInWindow();

        // Downloading can take seconds, so it runs on its own thread and the window stays responsive.
        Thread loader = new Thread(() -> {
            if (!loadRates(service, backup, panel::addNotice)) {
                panel.showRatesUnavailable();
            }
        }, "rate-loader");
        loader.setDaemon(true);
        loader.start();
    }

    private static void useSystemLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (ReflectiveOperationException | UnsupportedLookAndFeelException e) {
            // Purely cosmetic: the window keeps the default Java look.
        }
    }

    /** Tries the current provider first, then swaps in the backup one (strategy changed at runtime). */
    private static boolean loadRates(ExchangeRateService service, ExchangeRateProvider backup,
                                     Consumer<String> messages) {
        try {
            service.refresh();
            return true;
        } catch (RateProviderException e) {
            messages.accept("Could not download rates from NBP: " + e.getMessage());
            messages.accept("Trying the backup file instead...");
        }
        service.setProvider(backup);
        try {
            service.refresh();
            return true;
        } catch (RateProviderException e) {
            messages.accept("Could not read the backup file either: " + e.getMessage());
            return false;
        }
    }

    private static void converse(ConversionSession session, BufferedReader input, PrintStream output) {
        try {
            while (!session.isFinished()) {
                output.print(session.prompt());
                output.flush();
                String line = input.readLine();
                if (line == null) {
                    // End of input: Ctrl+Z then Enter on Windows, Ctrl+D elsewhere.
                    output.println();
                    return;
                }
                session.handle(line);
            }
        } catch (IOException e) {
            output.println("Cannot read from the console: " + e.getMessage());
        }
    }
}
