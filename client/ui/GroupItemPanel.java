package client.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.regex.Matcher;

/** Một cuộc trò chuyện trong danh sách bên trái. */
public class GroupItemPanel extends ChatListRow {
    private final String groupName;
    private String subtitle;
    private String preview;
    private String previewTime;
    private int badgeCount;
    private boolean selected;
    private boolean privateChat;
    private boolean online;
    private AvatarPanel avatar;

    public GroupItemPanel(String groupName, String subtitle, int badgeCount, Runnable onClick) {
        super(72, groupName, onClick);
        this.groupName = groupName;
        this.subtitle = subtitle;
        this.badgeCount = badgeCount;
        avatar = AvatarPanel.group(groupName, 52, false);
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
        repaint();
    }

    public void setPreview(String preview) {
        setPreview(preview, null);
    }

    void setPreview(String preview, String time) {
        this.preview = preview;
        this.previewTime = time;
        repaint();
    }

    void setSubtitle(String subtitle) {
        this.subtitle = subtitle;
        repaint();
    }

    public void setOnline(boolean online) {
        this.online = online;
        avatar.setOnline(online);
        repaint();
    }

    public void setPrivateChat(boolean privateChat) {
        if (this.privateChat == privateChat) return;
        this.privateChat = privateChat;
        avatar = privateChat ? new AvatarPanel(groupName, 52, online, true)
                : AvatarPanel.group(groupName, 52, online);
        repaint();
    }

    public void setBadgeCount(int count) {
        badgeCount = count;
        repaint();
    }

    public int getBadgeCount() { return badgeCount; }
    public String getGroupName() { return groupName; }

    protected String defaultPreview() { return subtitle; }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        int center = getHeight() / 2;
        Color surface = paintSurface(g2, selected);
        avatar.paintAvatar(g2, 10, center - 26, surface);
        int right = getWidth() - 12;
        if (badgeCount > 0) {
            String count = badgeCount > 99 ? "99+" : String.valueOf(badgeCount);
            g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
            FontMetrics fm = g2.getFontMetrics();
            int width = Math.max(20, fm.stringWidth(count) + 10);
            g2.setColor(ChatTheme.ACCENT);
            g2.fillRoundRect(right - width, center - 10, width, 20, 20, 20);
            g2.setColor(Color.WHITE);
            g2.drawString(count, right - (width + fm.stringWidth(count)) / 2,
                    center - fm.getHeight() / 2 + fm.getAscent());
            right -= width + 8;
        }
        drawLine(g2, groupName, 74, center - 5, right, ChatTheme.TEXT, Font.BOLD, 15);
        String line = preview == null || preview.isBlank() ? defaultPreview() : preview;
        if (previewTime != null && !previewTime.isBlank()) {
            g2.setFont(UIUtils.fontForText(previewTime, Font.PLAIN, 12));
            FontMetrics fm = g2.getFontMetrics();
            int width = fm.stringWidth(previewTime);
            if (right - width > 151) {
                g2.setColor(ChatTheme.MUTED);
                g2.drawString(previewTime, right - width, center + 15);
                right -= width + 9;
            }
        }
        drawLine(g2, line, 74, center + 15, right, badgeCount > 0 ? ChatTheme.TEXT : ChatTheme.MUTED,
                badgeCount > 0 ? Font.BOLD : Font.PLAIN, 13);
        g2.dispose();
    }
}

/** Hành vi chuột, bàn phím và cắt dòng dùng chung cho hai danh sách. */
abstract class ChatListRow extends JPanel {
    private static final Color SELECTED = new Color(0x233445);
    private boolean hover;

    ChatListRow(int height, String name, Runnable onClick) {
        setOpaque(false);
        setAlignmentX(Component.LEFT_ALIGNMENT);
        setPreferredSize(new Dimension(220, height));
        setMinimumSize(new Dimension(0, height));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        getAccessibleContext().setAccessibleName(name);
        setToolTipText(name);
        setFocusable(onClick != null);
        if (onClick == null) return;
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
            @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            @Override public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e) && e.getClickCount() == 1) onClick.run();
            }
        });
        getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "open");
        getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0), "open");
        getActionMap().put("open", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { onClick.run(); }
        });
        addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) {
                scrollRectToVisible(new Rectangle(0, 0, getWidth(), getHeight()));
                repaint();
            }
            @Override public void focusLost(FocusEvent e) { repaint(); }
        });
    }

    protected Color paintSurface(Graphics2D g, boolean selected) {
        UIUtils.enableAntialiasing(g);
        Color surface = selected ? SELECTED : hover ? ChatTheme.HOVER : ChatTheme.PANEL;
        if (selected || hover) {
            g.setColor(surface);
            g.fillRoundRect(0, 1, getWidth(), getHeight() - 2, 16, 16);
        }
        if (hasFocus()) {
            g.setColor(ChatTheme.ACCENT);
            g.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 16, 16);
        }
        return surface;
    }

    protected static void drawLine(Graphics2D g, String text, int x, int baseline, int right,
                                   Color color, int style, int size) {
        if (text == null || text.isEmpty() || right <= x) return;
        g.setFont(UIUtils.fontForText(text, style, size));
        g.setColor(color);
        FontMetrics fm = g.getFontMetrics();
        if (fm.stringWidth(text) > right - x) {
            // Cắt theo cụm ký tự để giữ nguyên dấu tiếng Việt và emoji ghép.
            int available = right - x - fm.stringWidth("…");
            if (available < 0) return;
            Matcher symbols = AvatarPanel.SYMBOL.matcher(text);
            int end = 0;
            while (symbols.find() && fm.stringWidth(text.substring(0, symbols.end())) <= available) {
                end = symbols.end();
            }
            text = text.substring(0, end) + "…";
        }
        g.drawString(text, x, baseline);
    }
}
