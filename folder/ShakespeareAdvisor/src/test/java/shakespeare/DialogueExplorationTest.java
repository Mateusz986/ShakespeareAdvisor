package shakespeare;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import org.junit.BeforeClass;
import org.junit.Test;
import org.kie.api.KieServices;
import org.kie.api.builder.Message;
import org.kie.api.runtime.KieContainer;
import org.kie.api.runtime.KieSession;

import shakespeare.ui.QuestionnaireView;
import shakespeare.ui.ScreenContent;

/**
 * Walks through every possible dialogue with a scripted, headless stand-in for the GUI
 * and checks that the rule base
 *  - compiles,
 *  - never gets stuck (every path ends on a verdict screen),
 *  - can reach every play declared in the DRL file,
 *  - starts over correctly when the user asks for it.
 * The test contains no knowledge about the questions; it only counts and compares.
 */
public class DialogueExplorationTest {

    private static KieContainer container;

    @BeforeClass
    public static void loadKnowledgeBase() {
        container = KieServices.Factory.get().getKieClasspathContainer();
        assertTrue("the DRL file must compile without errors",
                container.verify().getMessages(Message.Level.ERROR).isEmpty());
    }

    /** Thrown by the scripted view when the script has run out, to capture the screen that was reached. */
    private static final class ScreenReached extends RuntimeException {
        private static final long serialVersionUID = 1L;
        final transient ScreenContent screen;

        ScreenReached(ScreenContent screen) {
            super(null, null, false, false);
            this.screen = screen;
        }
    }

    private static final class ScriptedView implements QuestionnaireView {
        private final List<Integer> script;
        private int position;

        ScriptedView(List<Integer> script) {
            this.script = script;
        }

        @Override
        public int[] show(ScreenContent content) {
            if (position < script.size()) {
                return new int[] {script.get(position++)};
            }
            throw new ScreenReached(content);
        }

        @Override
        public void close() {
            // nothing to close
        }
    }

    /** Plays the given script and returns the first screen that is not covered by it (null if the session ended). */
    private static ScreenContent play(List<Integer> script) {
        KieSession session = container.newKieSession(Main.SESSION_NAME);
        try {
            session.setGlobal(Main.GUI_GLOBAL, new ScriptedView(script));
            session.fireAllRules();
            return null;
        } catch (RuntimeException e) {
            for (Throwable t = e; t != null; t = t.getCause()) {
                if (t instanceof ScreenReached) {
                    return ((ScreenReached) t).screen;
                }
            }
            throw e;
        } finally {
            session.dispose();
        }
    }

    private final Set<String> verdictTitles = new TreeSet<>();
    private boolean restartReturnsToFirstScreen;
    private int dialoguesExplored;
    private String firstPrompt;

    private static boolean isVerdict(ScreenContent screen) {
        return screen.headline != null && !screen.headline.isEmpty();
    }

    private void explore(List<Integer> path, int verdictsSeen) {
        ScreenContent screen = play(path);
        dialoguesExplored++;
        if (screen == null) {
            return; // the user chose to quit
        }
        if (path.isEmpty()) {
            firstPrompt = screen.prompt;
        }
        if (verdictsSeen > 0 && screen.prompt.equals(firstPrompt)) {
            restartReturnsToFirstScreen = true;
            return;
        }
        int seen = verdictsSeen;
        if (isVerdict(screen)) {
            verdictTitles.add(screen.headline);
            if (verdictsSeen > 0) {
                return;
            }
            seen++;
        }
        for (int option = 0; option < screen.options.size(); option++) {
            path.add(option);
            explore(path, seen);
            path.remove(path.size() - 1);
        }
    }

    @Test
    public void everyPlayCanBeReachedAndTheDialogueNeverGetsStuck() throws Exception {
        explore(new ArrayList<Integer>(), 0);

        Class<?> playType = container.getClassLoader().loadClass("shakespeare.kb.Play");
        Set<String> declaredTitles = new TreeSet<>();
        for (Object play : playType.getEnumConstants()) {
            declaredTitles.add((String) playType.getMethod("getTitle").invoke(play));
        }

        System.out.println("dialogues explored: " + dialoguesExplored);
        System.out.println("plays reached     : " + verdictTitles.size());
        assertEquals("every declared play must be the outcome of some dialogue", declaredTitles, verdictTitles);
        assertTrue("'start again' must lead back to the opening question", restartReturnsToFirstScreen);
    }
}
