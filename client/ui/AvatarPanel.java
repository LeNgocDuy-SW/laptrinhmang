package client.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Avatar cá nhân, hoặc hai hình tròn xếp chồng cho một nhóm. */
public class AvatarPanel extends JComponent {
    static final Pattern SYMBOL = Pattern.compile("\\X");
    private static final Color ONLINE = new Color(0x39C45A);
    private final int size;
    private final boolean showStatus;
    private final String initial;
    private final String secondInitial;
    private final int colorIndex;
    private boolean online;

    public AvatarPanel(String name, int size) {
        this(name, size, false, false);
    }

    public AvatarPanel(String name, int size, boolean online, boolean showStatus) {
        this(name, size, online, showStatus, false);
    }

    public static AvatarPanel group(String name, int size, boolean online) {
        return new AvatarPanel(name, size, online, true, true);
    }

    private AvatarPanel(String name, int size, boolean online, boolean showStatus, boolean group) {
        this.size = size;
        this.online = online;
        this.showStatus = showStatus;
        String title = name == null ? "" : name.trim();
        Matcher symbols = SYMBOL.matcher(title);
        initial = symbols.find() ? symbols.group().toUpperCase(Locale.ROOT) : "?";
        if (group) {
            // Dùng chữ đầu của từ cuối hoặc ký tự thứ hai nếu tên chỉ có một từ.
            int lastWord = title.lastIndexOf(' ') + 1;
            boolean found = lastWord > 0 ? symbols.find(lastWord) : symbols.find();
            secondInitial = found ? symbols.group().toUpperCase(Locale.ROOT) : initial;
        } else {
            secondInitial = null;
        }
        colorIndex = Math.abs(title.hashCode() % UIUtils.AVATAR_GRADIENTS.length);
        Dimension d = new Dimension(size, size);
        setMinimumSize(d);
        setPreferredSize(d);
        setMaximumSize(d);
    }

    public void setOnline(boolean online) {
        if (this.online != online) {
            this.online = online;
            repaint();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        paintAvatar(g, (getWidth() - size) / 2, (getHeight() - size) / 2,
                isBackgroundSet() ? getBackground() : ChatTheme.PANEL);
    }

    void paintAvatar(Graphics g, int x, int y, Color surface) {
        Graphics2D g2 = (Graphics2D) g.create();
        UIUtils.enableAntialiasing(g2);
        g2.translate(x, y);
        int ring = Math.max(2, Math.round(size * 0.035f));
        if (secondInitial != null) {
            int d = Math.round(size * 0.68f);
            int backColor = (colorIndex + 3) % UIUtils.AVATAR_GRADIENTS.length;
            drawCircle(g2, size - d, 0, d, secondInitial, backColor, Math.round(d * 0.065f));
            g2.setColor(surface);
            g2.fillOval(-ring, size - d - ring, d + ring * 2, d + ring * 2);
            drawCircle(g2, 0, size - d, d, initial, colorIndex, 0);
        } else {
            drawCircle(g2, 0, 0, size, initial, colorIndex, 0);
        }
        if (showStatus && online) {
            int dot = Math.max(8, Math.round(size * (secondInitial == null ? 0.23f : 0.19f)));
            int pos = size - dot - ring;
            g2.setColor(surface);
            g2.fillOval(pos - ring, pos - ring, dot + ring * 2, dot + ring * 2);
            g2.setColor(ONLINE);
            g2.fillOval(pos, pos, dot, dot);
        }
        g2.dispose();
    }

    private static void drawCircle(Graphics2D g, int x, int y, int size, String letter, int index, int offset) {
        Color[] colors = UIUtils.AVATAR_GRADIENTS[index];
        g.setPaint(new GradientPaint(x, y, colors[1], x + size, y + size, colors[0].darker()));
        g.fill(new Ellipse2D.Float(x, y, size, size));
        g.setColor(Color.WHITE);
        g.setFont(UIUtils.fontForText(letter, Font.BOLD, Math.max(10, Math.round(size * 0.45f))));
        FontMetrics fm = g.getFontMetrics();
        // Dịch chữ phía sau lên bên phải để phần giao hai hình tròn không che chữ.
        g.drawString(letter, x + (size - fm.stringWidth(letter)) / 2 + offset,
                y + (size - fm.getHeight()) / 2 + fm.getAscent() - offset);
    }
}
