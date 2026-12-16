package shakespeare;

import org.kie.api.KieServices;
import org.kie.api.runtime.KieContainer;
import org.kie.api.runtime.KieSession;

import shakespeare.ui.SwingQuestionnaireView;

/**
 * Starts the expert system: loads the knowledge base from the classpath
 */
public final class Main {

    static final String SESSION_NAME = "ShakespeareKS";
    static final String GUI_GLOBAL = "ui";

    private Main() {
    }

    public static void main(String[] args) {
        KieServices services = KieServices.Factory.get();
        KieContainer container = services.getKieClasspathContainer();
        KieSession session = container.newKieSession(SESSION_NAME);
        try {
            session.setGlobal(GUI_GLOBAL, new SwingQuestionnaireView());
            session.fireAllRules();
        } finally {
            session.dispose();
        }
    }
}
