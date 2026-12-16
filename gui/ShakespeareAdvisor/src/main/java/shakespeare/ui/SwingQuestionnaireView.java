package shakespeare.ui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.stream.IntStream;

import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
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
import javax.swing.JTextPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;

public final class SwingQuestionnaireView implements QuestionnaireView {

    private static final Color PARCHMENT = new Color(0xF3EAD3);
    private static final Color INK = new Color(0x3B2F2F);
    private static final Color ACCENT = new Color(0x8C2F1B);
    private static final Color SURFACE_BG = new Color(0xE6D7B5);
    private static final Color SURFACE_HOVER_BG = new Color(0xDEC99E);
    private static final Color SELECTED_BG = new Color(0x8C2F1B);
    private static final Color SURFACE_BORDER = new Color(0x6E5844);
    private static final Color SELECTED_BORDER = new Color(0x4A150B);
    private static final Color SELECTED_TEXT = new Color(0xFDF8EC);

    private static final Font TITLE_FONT = new Font(Font.SERIF, Font.BOLD | Font.ITALIC, 28);
    private static final Font HEADLINE_FONT = new Font(Font.SERIF, Font.BOLD, 30);
    private static final Font DETAILS_FONT = new Font(Font.SERIF, Font.ITALIC, 17);
    private static final Font OPTION_FONT = new Font(Font.SERIF, Font.PLAIN, 18);
    private static final Font BUTTON_FONT = new Font(Font.SERIF, Font.BOLD, 17);

    private static final int WINDOW_WIDTH = 760;
    private static final int WINDOW_HEIGHT = 600;
    private static final int TEXT_WIDTH = 620;
    private static final int CARD_WIDTH = 560;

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
                // the default look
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

        column.add(centeredTitle(content.prompt, TITLE_FONT, ACCENT, TEXT_WIDTH));
        column.add(Box.createVerticalStrut(14));
        if (hasText(content.headline)) {
            column.add(centeredTitle(content.headline, HEADLINE_FONT, ACCENT, TEXT_WIDTH));
            column.add(Box.createVerticalStrut(10));
        }
        if (hasText(content.details)) {
            column.add(centeredTitle(content.details, DETAILS_FONT, INK, TEXT_WIDTH));
            column.add(Box.createVerticalStrut(12));
        }
        column.add(Box.createVerticalStrut(40));

        JButton confirm = createPrimaryButton(content.confirmLabel);

        List<AbstractButton> choices = new ArrayList<>();
        List<Runnable> styleRefreshers = new ArrayList<>();
        ButtonGroup group = new ButtonGroup();
        
        for (int i = 0; i < content.options.size(); i++) {
            String text = content.options.get(i);
            AbstractButton choice = new JRadioButton();
            choice.setVisible(false);
            choice.setSelected(i == content.preselected);
            group.add(choice);
            choices.add(choice);

            OptionCardResult cardResult = optionCard(choice, text, choices, confirm, styleRefreshers);
            styleRefreshers.add(cardResult.refreshStyle);
            column.add(cardResult.wrapper);
            column.add(Box.createVerticalStrut(10));
        }

        styleRefreshers.forEach(Runnable::run);
        confirm.setEnabled(anySelected(choices));
        confirm.addActionListener(e -> {
            int[] picked = selectedIndices(choices);
            confirm.setEnabled(false);
            choices.forEach(c -> c.setEnabled(false));
            styleRefreshers.forEach(Runnable::run);
            reply.complete(picked);
        });

        JScrollPane scroll = new JScrollPane(column,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        bottom.setOpaque(false);
        bottom.add(confirm);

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

    private static JButton createPrimaryButton(String labelText) {
        String text = (labelText == null || labelText.isBlank()) ? "Next" : labelText;
        JButton button = new JButton(text) {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                    Color bg;
                    Color fg;
                    Color border;

                    if (getModel().isPressed() && isEnabled()) {
                        bg = SELECTED_BG;
                        fg = SELECTED_TEXT;
                        border = SELECTED_BORDER;
                    } else if (getModel().isRollover() && isEnabled()) {
                        bg = SURFACE_HOVER_BG;
                        fg = INK;
                        border = SURFACE_BORDER;
                    } else {
                        bg = SURFACE_BG;
                        fg = INK;
                        border = SURFACE_BORDER;
                    }

                    int w = getWidth();
                    int h = getHeight();
                    int arc = 6;

                    g2.setColor(bg);
                    g2.fillRoundRect(0, 0, w - 1, h - 1, arc, arc);

                    g2.setColor(border);
                    g2.setStroke(new BasicStroke(1.8f));
                    g2.drawRoundRect(0, 0, w - 1, h - 1, arc, arc);

                    setForeground(fg);
                    super.paintComponent(g2);
                } finally {
                    g2.dispose();
                }
            }
        };

        button.setFont(BUTTON_FONT);
        button.setFocusPainted(false);
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setRolloverEnabled(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setMargin(new Insets(10, 28, 10, 28));
        return button;
    }

    private static OptionCardResult optionCard(
            AbstractButton choice,
            String text,
            List<AbstractButton> allChoices,
            JButton confirm,
            List<Runnable> allRefreshers) {

    	JTextPane label = centeredOptionText(text, OPTION_FONT, INK, CARD_WIDTH - 36);
    	
        JPanel card = new JPanel(new BorderLayout()) {
            private static final long serialVersionUID = 1L;

            @Override
            public Dimension getPreferredSize() {
                Dimension d = super.getPreferredSize();
                return new Dimension(CARD_WIDTH, d.height);
            }

            @Override
            public Dimension getMaximumSize() {
                return getPreferredSize();
            }

            @Override
            public Dimension getMinimumSize() {
                return getPreferredSize();
            }
        };
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        card.add(label, BorderLayout.CENTER);

        final boolean[] hovered = { false };

        Runnable refreshStyle = () -> {
            boolean selected = choice.isSelected();
            boolean enabled = choice.isEnabled();

            Color bg;
            Color borderColor;
            Color fg;

            if (selected) {
                bg = SELECTED_BG;
                borderColor = SELECTED_BORDER;
                fg = SELECTED_TEXT;
            } else if (hovered[0] && enabled) {
                bg = SURFACE_HOVER_BG;
                borderColor = SURFACE_BORDER;
                fg = INK;
            } else {
                bg = SURFACE_BG;
                borderColor = SURFACE_BORDER;
                fg = INK;
            }

            Border line = BorderFactory.createLineBorder(borderColor, 2);
            Border padding = new EmptyBorder(12, 18, 12, 18);
            card.setBorder(new CompoundBorder(line, padding));
            card.setBackground(bg);
            label.setForeground(fg);
        };

        MouseAdapter toggleHandler = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (!choice.isEnabled()) {
                    return;
                }
                choice.doClick();
                confirm.setEnabled(anySelected(allChoices));
                allRefreshers.forEach(Runnable::run);
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                hovered[0] = true;
                refreshStyle.run();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovered[0] = false;
                refreshStyle.run();
            }
        };

        card.addMouseListener(toggleHandler);
        label.addMouseListener(toggleHandler);

        JPanel wrapper = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0)) {
            private static final long serialVersionUID = 1L;

            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        wrapper.setOpaque(false);
        wrapper.setAlignmentX(Component.CENTER_ALIGNMENT);
        wrapper.add(choice);
        wrapper.add(card);

        return new OptionCardResult(wrapper, refreshStyle);
    }

    private static JComponent centeredWrappedText(String text, Font font, Color color, int width) {
        JPanel wrapper = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0)) {
            private static final long serialVersionUID = 1L;

            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        wrapper.setOpaque(false);
        wrapper.setAlignmentX(Component.CENTER_ALIGNMENT);
        wrapper.add(wrappedText(text, font, color, width));
        return wrapper;
    }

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
        area.setAlignmentX(Component.CENTER_ALIGNMENT);
        return area;
    }

    private static JComponent centeredTitle(String text, Font font, Color color, int width) {
        JTextPane pane = new JTextPane();
        pane.setText(text);
        pane.setEditable(false);
        pane.setFocusable(false);
        pane.setOpaque(false);
        pane.setBorder(null);
        pane.setFont(font);
        pane.setForeground(color);

        SimpleAttributeSet centerStyle = new SimpleAttributeSet();
        StyleConstants.setAlignment(centerStyle, StyleConstants.ALIGN_CENTER);
        StyledDocument doc = pane.getStyledDocument();
        doc.setParagraphAttributes(0, doc.getLength(), centerStyle, false);

        pane.setSize(new Dimension(width, Short.MAX_VALUE));
        int height = pane.getPreferredSize().height;
        Dimension size = new Dimension(width, height);
        pane.setPreferredSize(size);
        pane.setMaximumSize(size);

        JPanel row = new JPanel();
        row.setLayout(new BoxLayout(row, BoxLayout.X_AXIS));
        row.setOpaque(false);
        row.setAlignmentX(Component.CENTER_ALIGNMENT);
        row.add(Box.createHorizontalGlue());
        row.add(pane);
        row.add(Box.createHorizontalGlue());
        return row;
    }
    
    private static JTextPane centeredOptionText(String text, Font font, Color color, int width) {
        JTextPane pane = new JTextPane();
        pane.setText(text);
        pane.setEditable(false);
        pane.setFocusable(false);
        pane.setOpaque(false);
        pane.setBorder(null);
        pane.setFont(font);
        pane.setForeground(color);

        SimpleAttributeSet centerStyle = new SimpleAttributeSet();
        StyleConstants.setAlignment(centerStyle, StyleConstants.ALIGN_CENTER);
        StyledDocument doc = pane.getStyledDocument();
        doc.setParagraphAttributes(0, doc.getLength(), centerStyle, false);

        pane.setSize(new Dimension(width, Short.MAX_VALUE));
        Dimension size = new Dimension(width, pane.getPreferredSize().height);
        pane.setPreferredSize(size);
        pane.setMaximumSize(size);
        return pane;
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

    private static final class OptionCardResult {
        private final JComponent wrapper;
        private final Runnable refreshStyle;

        private OptionCardResult(JComponent wrapper, Runnable refreshStyle) {
            this.wrapper = wrapper;
            this.refreshStyle = refreshStyle;
        }
    }
}