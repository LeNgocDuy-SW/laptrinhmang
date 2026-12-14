package client.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;

/** Dark controls scoped to the chat window. */
final class ChatTheme {
    static final Color BACKDROP = new Color(0x191A1C);
    static final Color PANEL = new Color(0x242526);
    static final Color FIELD = new Color(0x3A3B3C);
    static final Color HOVER = new Color(0x343537);
    static final Color TEXT = new Color(0xE7E9ED);
    static final Color MUTED = new Color(0xB0B3B8);
    static final Color ACCENT = new Color(0x3094FF);
    static final Color ACTIVE = new Color(0x263D55);
    static final Color LIGHT_BLUE = new Color(0x77B7FF);
    static final Color DIVIDER = new Color(0x1C1D1E);
    static final Color DANGER = new Color(0xFF8888);
    static final Color CLEAR = new Color(0, true);
    private ChatTheme() {}

    static JPanel panel(LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setOpaque(false);
        return p;
    }

    static JPanel column() {
        JPanel p = panel(null);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        return p;
    }

    static JPanel rounded(Color bg, int arc, LayoutManager layout) {
        JPanel p = new JPanel(layout) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D copy = (Graphics2D) g.create();
                UIUtils.enableAntialiasing(copy);
                copy.setColor(getBackground());
                copy.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
                copy.dispose();
                super.paintComponent(g);
            }
        };
        p.setOpaque(false);
        p.setBackground(bg);
        return p;
    }

    static JLabel label(String text, int style, int size, Color color) {
        JLabel label = new JLabel();
        label.putClientProperty("html.disable", true);
        label.setText(text);
        label.setFont(UIUtils.fontForText(text, style, size));
        label.setForeground(color);
        return label;
    }

    static JTextField input(String hint) {
        JTextField field = new JTextField() {
            @Override protected void paintComponent(Graphics g) {
                if (getDocument().getLength() == 0) {
                    Graphics2D copy = (Graphics2D) g.create();
                    UIUtils.enableAntialiasing(copy);
                    copy.setFont(new Font("Segoe UI", Font.PLAIN, getFont().getSize()));
                    FontMetrics fm = copy.getFontMetrics();
                    copy.setColor(MUTED);
                    copy.drawString(hint, getInsets().left + 1, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                    copy.dispose();
                }
                super.paintComponent(g);
            }
        };
        field.getAccessibleContext().setAccessibleName(hint);
        field.setOpaque(false);
        field.setBorder(new EmptyBorder(0, 0, 0, 0));
        field.setFont(UIUtils.emojiFont(Font.PLAIN, 15));
        field.setForeground(TEXT);
        field.setCaretColor(ACCENT);
        field.setSelectionColor(new Color(0x225BA4));
        field.setSelectedTextColor(Color.WHITE);
        return field;
    }

    static JPanel searchBox(JTextField field) {
        JPanel search = rounded(FIELD, 40, new BorderLayout(7, 0));
        search.setPreferredSize(new Dimension(100, 38));
        search.setBorder(new EmptyBorder(0, 11, 0, 10));
        search.add(new JLabel(ChatIcon.icon("search", 19, MUTED)), BorderLayout.WEST);
        search.add(field);
        return search;
    }

    static void onEdit(JTextField field, Runnable action) {
        field.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { action.run(); }
            public void removeUpdate(DocumentEvent e) { action.run(); }
            public void changedUpdate(DocumentEvent e) { action.run(); }
        });
    }

    static JButton button(String label, Runnable action) {
        JButton b = new JButton(label) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D copy = (Graphics2D) g.create();
                UIUtils.enableAntialiasing(copy);
                int arc = getHeight();
                copy.setColor(getBackground());
                copy.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
                if (getModel().isPressed() || getModel().isRollover()) {
                    copy.setColor(new Color(255, 255, 255, getModel().isPressed() ? 45 : 23));
                    copy.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
                }
                if (isFocusOwner()) {
                    copy.setColor(LIGHT_BLUE);
                    copy.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, arc, arc);
                }
                copy.dispose();
                super.paintComponent(g);
            }
        };
        b.putClientProperty("html.disable", true);
        b.setFont(UIUtils.fontForText(label, Font.BOLD, 14));
        b.setForeground(TEXT);
        b.setBackground(FIELD);
        b.setOpaque(false);
        b.setContentAreaFilled(false);
        b.setFocusPainted(false);
        b.setBorder(new EmptyBorder(0, 12, 0, 12));
        b.setRolloverEnabled(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setPreferredSize(new Dimension(b.getPreferredSize().width, 38));
        if (action != null) b.addActionListener(e -> action.run());
        return b;
    }

    static JButton iconButton(String name, String hint, int size, Color color, Runnable action) {
        JButton b = button("", action);
        b.setBackground(CLEAR);
        b.setBorder(null);
        b.setPreferredSize(new Dimension(36, 36));
        setIcon(b, name, hint, size, color);
        return b;
    }

    static void setIcon(JButton button, String name, String hint, int size, Color color) {
        button.setIcon(ChatIcon.icon(name, size, color));
        button.setToolTipText(hint);
        button.getAccessibleContext().setAccessibleName(hint);
    }

    static JButton rowButton(String text, String icon, Runnable action) {
        JButton b = button(text, action);
        b.setBackground(CLEAR);
        b.setIcon(ChatIcon.icon(icon, 19, TEXT));
        b.setIconTextGap(10);
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setPreferredSize(new Dimension(100, 40));
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        return b;
    }

    static JPopupMenu popup() {
        JPopupMenu menu = new JPopupMenu();
        menu.setBackground(new Color(0x2E2F31));
        menu.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(FIELD), new EmptyBorder(5, 5, 5, 5)));
        return menu;
    }

    static void menuItem(JPopupMenu menu, String name, String icon, Runnable action) {
        JMenuItem item = new JMenuItem();
        item.setUI(new javax.swing.plaf.basic.BasicMenuItemUI() {
            @Override protected void installDefaults() {
                super.installDefaults();
                selectionBackground = FIELD;
                selectionForeground = TEXT;
            }
        });
        item.putClientProperty("html.disable", true);
        item.setText(name);
        item.setBackground(menu.getBackground());
        item.setForeground(TEXT);
        item.setFont(UIUtils.fontForText(name, Font.PLAIN, 14));
        item.setIcon(ChatIcon.icon(icon, 18, MUTED));
        item.setBorder(new EmptyBorder(8, 6, 8, 12));
        item.addActionListener(e -> action.run());
        menu.add(item);
    }

    static JScrollPane scroll(Component view) {
        JScrollPane scroll = new JScrollPane(view, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        // Keep long names inside their column, even if a label's preferred width is larger.
        scroll.getViewport().setLayout(new ViewportLayout() {
            @Override public void layoutContainer(Container parent) {
                super.layoutContainer(parent);
                JViewport viewport = (JViewport) parent;
                Component content = viewport.getView();
                if (content != null && content.getWidth() > viewport.getWidth()) {
                    content.setSize(viewport.getWidth(), content.getHeight());
                }
            }
        });
        JScrollBar bar = scroll.getVerticalScrollBar();
        bar.setUI(new ModernScrollBarUI(true));
        bar.setOpaque(false);
        bar.setPreferredSize(new Dimension(10, 0));
        bar.setUnitIncrement(24);
        return scroll;
    }
}
