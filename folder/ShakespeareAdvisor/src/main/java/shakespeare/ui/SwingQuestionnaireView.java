package shakespeare.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.stream.IntStream;

import javax.swing.AbstractButton;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;

/**
 * Swing implementation of the questionnaire window. It is deliberately generic:
 * every piece of text it displays arrives inside a {@link ScreenContent}.
 *
 * The rule engine calls {@link #show(ScreenContent)} from its own thread; the
 * window is built and updated on the Swing event thread.
 */
public final class SwingQuestionnaireView implements QuestionnaireView {

    private static final Color PARCHMENT = new Color(0xF3EAD3);
    private static final Color INK = new Color(0x3B2F2F);
    private static final Color ACCENT = new Color(0x8C2F1B);

    private static final Font PROMPT_FONT = new Font(Font.SERIF, Font.BOLD, 22);
    private static final Font HEADLINE_FONT = new Font(Font.SERIF, Font.BOLD, 30);
    private static final Font DETAILS_FONT = new Font(Font.SERIF, Font.ITALIC, 17);
    private static final Font OPTION_FONT = new Font(Font.SERIF, Font.PLAIN, 18);

    private static final int WINDOW_WIDTH = 760;
    private static final int WINDOW_HEIGHT = 600;
    private static final int TEXT_WIDTH = 640;
    private static final int OPTION_TEXT_WIDTH = 590;

    /** Touched only on the Swing event thread. */
    private JFrame frame;

    @Override
    public int[] show(ScreenContent content) {
        CompletableFuture<int[]> reply = new CompletableFuture<>();
        SwingUtilities.invokeLater(() -> {
            try {
                display(content, reply);
            } catch (RuntimeException e) {
                reply.completeExceptionally(e);
            }
        });
        try {
            return reply.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        } catch (ExecutionException e) {
            throw new IllegalStateException(e.getCause());
        }
    }

    @Override
    public void close() {
        SwingUtilities.invokeLater(() -> {
            if (frame != null) {
                frame.dispose();
            }
        });
    }

    private void display(ScreenContent content, CompletableFuture<int[]> reply) {
        if (frame == null) {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // the default look and feel is fine
            }
            frame = new JFrame();
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(WINDOW_WIDTH, WINDOW_HEIGHT);
            frame.setResizable(false);
            frame.setLocationRelativeTo(null);
        }
        frame.setTitle(content.windowTitle);

        JPanel column = new JPanel();
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
        column.setOpaque(false);
        column.add(wrappedText(content.prompt, PROMPT_FONT, INK, TEXT_WIDTH));
        column.add(Box.createVerticalStrut(14));
        if (hasText(content.headline)) {
            column.add(wrappedText(content.headline, HEADLINE_FONT, ACCENT, TEXT_WIDTH));
            column.add(Box.createVerticalStrut(10));
        }
        if (hasText(content.details)) {
            column.add(wrappedText(content.details, DETAILS_FONT, INK, TEXT_WIDTH));
            column.add(Box.createVerticalStrut(14));
        }

        JButton confirm = new JButton(content.confirmLabel);
        confirm.setFont(OPTION_FONT);

        List<AbstractButton> choices = new ArrayList<>();
        ButtonGroup group = content.multipleChoice ? null : new ButtonGroup();
        for (int i = 0; i < content.options.size(); i++) {
            String text = content.options.get(i);
            AbstractButton choice = content.multipleChoice ? new JCheckBox() : new JRadioButton();
            choice.getAccessibleContext().setAccessibleName(text);
            choice.setOpaque(false);
            choice.setFocusPainted(false);
            choice.setSelected(i == content.preselected);
            choice.addActionListener(e -> confirm.setEnabled(anySelected(choices)));
            if (group != null) {
                group.add(choice);
            }
            choices.add(choice);
            column.add(optionRow(choice, text));
            column.add(Box.createVerticalStrut(6));
        }
        confirm.setEnabled(anySelected(choices));
        confirm.addActionListener(e -> {
            int[] picked = selectedIndices(choices);
            confirm.setEnabled(false);
            choices.forEach(c -> c.setEnabled(false));
            reply.complete(picked);
        });

        JScrollPane scroll = new JScrollPane(column,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        bottom.add(confirm, BorderLayout.EAST);

        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(PARCHMENT);
        root.setBorder(new EmptyBorder(28, 36, 18, 36));
        root.add(scroll, BorderLayout.CENTER);
        root.add(bottom, BorderLayout.SOUTH);

        frame.setContentPane(root);
        frame.getRootPane().setDefaultButton(confirm);
        frame.revalidate();
        frame.repaint();
        if (!frame.isVisible()) {
            frame.setVisible(true);
        }
    }

    /** A selection control with its (wrapping) text next to it; clicking the text toggles the control. */
    private static JComponent optionRow(AbstractButton choice, String text) {
        JTextArea label = wrappedText(text, OPTION_FONT, INK, OPTION_TEXT_WIDTH);
        label.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (choice.isEnabled()) {
                    choice.doClick();
                }
            }
        });
        JPanel marker = new JPanel(new BorderLayout());
        marker.setOpaque(false);
        marker.add(choice, BorderLayout.NORTH);

        JPanel row = new JPanel(new BorderLayout(6, 0)) {
            private static final long serialVersionUID = 1L;

            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        row.setOpaque(false);
        row.setAlignmentX(JPanel.LEFT_ALIGNMENT);
        row.add(marker, BorderLayout.WEST);
        row.add(label, BorderLayout.CENTER);
        return row;
    }

    /** Read-only text that wraps at a fixed width, so its height is known before layout. */
    private static JTextArea wrappedText(String text, Font font, Color color, int width) {
        JTextArea area = new JTextArea(text);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setEditable(false);
        area.setFocusable(false);
        area.setOpaque(false);
        area.setBorder(null);
        area.setFont(font);
        area.setForeground(color);
        area.setSize(new Dimension(width, Short.MAX_VALUE));
        Dimension size = new Dimension(width, area.getPreferredSize().height);
        area.setPreferredSize(size);
        area.setMaximumSize(size);
        area.setAlignmentX(JPanel.LEFT_ALIGNMENT);
        return area;
    }

    private static boolean hasText(String text) {
        return text != null && !text.isEmpty();
    }

    private static boolean anySelected(List<AbstractButton> choices) {
        return choices.stream().anyMatch(AbstractButton::isSelected);
    }

    private static int[] selectedIndices(List<AbstractButton> choices) {
        return IntStream.range(0, choices.size())
                .filter(i -> choices.get(i).isSelected())
                .toArray();
    }
}
