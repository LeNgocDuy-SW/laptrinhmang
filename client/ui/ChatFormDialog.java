package client.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;

/** Shared layout and keyboard controls for the chat window's modal forms. */
abstract class ChatFormDialog extends JDialog {
    private final JPanel fields = new JPanel(new GridLayout(0, 1, 0, 12));
    private final JLabel error = ChatTheme.label(" ", Font.PLAIN, 13, new Color(0xFF9A9F));

    ChatFormDialog(JFrame parent, String title, String icon) {
        super(parent, title, true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(ChatTheme.PANEL);
        root.setBorder(new EmptyBorder(22, 24, 22, 24));
        setContentPane(root);

        JLabel heading = ChatTheme.label(title, Font.BOLD, 20, ChatTheme.TEXT);
        heading.setIcon(ChatIcon.icon(icon, 24, ChatTheme.ACCENT));
        heading.setIconTextGap(10);
        heading.setBorder(new EmptyBorder(0, 0, 18, 0));
        root.add(heading, BorderLayout.NORTH);
        fields.setOpaque(false);
        root.add(fields, BorderLayout.CENTER);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    final <T extends JTextField> T addField(String name, T input) {
        JPanel row = new JPanel(new BorderLayout(0, 6));
        row.setOpaque(false);
        JLabel label = ChatTheme.label(name, Font.BOLD, 13, ChatTheme.TEXT);
        label.setLabelFor(input);
        row.add(label, BorderLayout.NORTH);

        JPanel box = ChatTheme.rounded(ChatTheme.FIELD, 18, new BorderLayout());
        box.setPreferredSize(new Dimension(340, 42));
        box.setBorder(new EmptyBorder(0, 12, 0, 12));
        input.setOpaque(false);
        input.setBorder(null);
        input.setForeground(ChatTheme.TEXT);
        input.setCaretColor(ChatTheme.ACCENT);
        if (input instanceof JPasswordField) input.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        input.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { label.setForeground(ChatTheme.ACCENT); }
            @Override public void focusLost(FocusEvent e) { label.setForeground(ChatTheme.TEXT); }
        });
        box.add(input);
        row.add(box, BorderLayout.CENTER);
        fields.add(row);
        return input;
    }

    final void addActions(String actionLabel, Runnable submit) {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        error.setBorder(new EmptyBorder(5, 0, 7, 0));
        footer.add(error, BorderLayout.NORTH);
        JPanel actions = new JPanel(new GridLayout(1, 2, 10, 0));
        actions.setOpaque(false);
        actions.add(ChatTheme.button("Hủy", this::dispose));
        JButton primary = ChatTheme.button(actionLabel, submit);
        primary.setBackground(new Color(0x1665E7));
        primary.setForeground(Color.WHITE);
        actions.add(primary);
        footer.add(actions, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(primary);
        pack();
        setLocationRelativeTo(getOwner());
    }

    final void showError(JTextField field, String message) {
        error.setText(message);
        field.requestFocusInWindow();
        field.selectAll();
    }
}
