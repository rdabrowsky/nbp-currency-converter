package nbp.currency.converter.ui;

/**
 * State: one step of the conversation with the user. Each step validates its own input
 * and decides which step comes next.
 */
interface ConversionState {

    /** Called once when the conversation moves to this step. */
    default void enter(ConversionSession session) {
    }

    /** Text asking the user for the input this step expects. */
    String prompt(ConversionSession session);

    /** Receives trimmed, non-null input; on invalid input explains the problem and stays in this step. */
    void handle(ConversionSession session, String input);
}
