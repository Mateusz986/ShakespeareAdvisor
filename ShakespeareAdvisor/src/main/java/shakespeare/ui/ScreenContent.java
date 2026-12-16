package shakespeare.ui;

import java.util.List;

/**
 * Everything the GUI needs to draw one screen.
 */
public final class ScreenContent {

    public final String windowTitle;
    public final String prompt;
    public final String headline;
    public final String details;
    public final List<String> options;
    public final boolean multipleChoice;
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
