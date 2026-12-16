package shakespeare.ui;

/**
 * The only thing the rule base knows about the user interface. It is handed to the
 * session as a global, so the rules can show a screen and wait for the user's choice.
 */
public interface QuestionnaireView {

    /**
     * Shows one screen and blocks until the user confirms.
     *
     * @return indices (into {@link ScreenContent#options}) of the options the user chose
     */
    int[] show(ScreenContent content);

    /** Closes the window. */
    void close();
}
