package shakespeare.ui;

import java.util.List;

/**
 * Everything the GUI needs to draw one screen. All of it is produced by the rule
 * base (Shakespeare.drl); this class is a plain, domain-agnostic data holder.
 */
public final class ScreenContent {

    public final String windowTitle;
    public final String prompt;
    /** Optional emphasised line below the prompt, may be null or empty. */
    public final String headline;
    /** Optional explanatory text, may be null or empty. */
    public final String details;
    public final List<String> options;
    /** true: check boxes (any number of answers), false: radio buttons (exactly one). */
    public final boolean multipleChoice;
    /** Index of the option that is ticked initially, or a negative number for none. */
    public final int preselected;
    public final String confirmLabel;

    public ScreenContent(String windowTitle, String prompt, String headline, String details,
                         List<String> options, boolean multipleChoice, int preselected,
                         String confirmLabel) {
        this.windowTitle = windowTitle;
        this.prompt = prompt;
        this.headline = headline;
        this.details = details;
        this.options = options;
        this.multipleChoice = multipleChoice;
        this.preselected = preselected;
        this.confirmLabel = confirmLabel;
    }
}
