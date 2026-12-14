package client.ui;

import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.swing.text.StyleContext;

/**
 * UIUtils: Cung cấp màu sắc, font chữ và các hàm hỗ trợ vẽ Graphics2D hiện đại.
 */
public class UIUtils {
    // Neutral surfaces with a restrained teal accent.
    public static final Color BG_MAIN = new Color(243, 246, 245);
    public static final Color BG_CARD = Color.WHITE;
    public static final Color BG_SIDEBAR = new Color(248, 250, 249);

    public static final Color PRIMARY_BLUE = new Color(15, 118, 110);
    public static final Color PRIMARY_HOVER = new Color(17, 94, 89);

    // Màu bong bóng chat
    public static final Color BUBBLE_MY_BG = new Color(220, 242, 238);
    public static final Color BUBBLE_MY_TEXT = new Color(20, 62, 57);
    public static final Color BUBBLE_OTHER_BG = Color.WHITE;
    public static final Color BUBBLE_OTHER_TEXT = new Color(31, 41, 55);
    public static final Color BUBBLE_PRIVATE_BG = new Color(237, 233, 254); // Lavender pastel
    public static final Color BUBBLE_PRIVATE_TEXT = new Color(91, 33, 182);

    public static final Color BORDER_LIGHT = new Color(229, 231, 235);
    public static final Color TEXT_DARK = new Color(17, 24, 39);
    public static final Color TEXT_MUTED = new Color(156, 163, 175);
    public static final Color TEXT_SECONDARY = new Color(107, 114, 128);

    public static final Color ONLINE_GREEN = new Color(16, 185, 129);
    public static final Color OFFLINE_GRAY = new Color(156, 163, 175);
    public static final Color BADGE_RED = new Color(239, 68, 68);
    public static final Color GOLD_ADMIN = new Color(217, 119, 6);

    // Mảng các dải màu Gradient sang trọng cho Avatar
    public static final Color[][] AVATAR_GRADIENTS = {
            {new Color(255, 107, 107), new Color(255, 159, 67)},   // Sunset orange
            {new Color(72, 52, 212), new Color(104, 109, 224)},   // Deep purple
            {new Color(34, 166, 179), new Color(112, 161, 255)},  // Ocean cyan
            {new Color(235, 77, 75), new Color(240, 147, 43)},    // Warm red
            {new Color(106, 176, 76), new Color(186, 220, 88)},   // Emerald lime
            {new Color(224, 86, 253), new Color(104, 109, 224)},  // Neon pink-purple
            {new Color(30, 144, 255), new Color(0, 210, 211)}     // Sky blue
    };

    public static void enableAntialiasing(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
    }

    // StyleContext keeps Swing's fallback for Vietnamese glyphs missing from
    // the physical emoji font. Dialog alone misses several picker emoji on Windows.
    public static Font emojiFont(int style, int size) {
        return StyleContext.getDefaultStyleContext().getFont("Segoe UI Emoji", style, size);
    }

    public static Font fontForText(String text, Font preferredFont) {
        if (preferredFont == null || text == null || preferredFont.canDisplayUpTo(text) == -1) {
            return preferredFont;
        }
        Font emoji = emojiFont(preferredFont.getStyle(), preferredFont.getSize());
        if (emoji.canDisplayUpTo(text) == -1) return emoji;
        Font dialog = new Font(Font.DIALOG, preferredFont.getStyle(), preferredFont.getSize());
        return dialog.canDisplayUpTo(text) == -1 ? dialog : emoji;
    }

    public static Font fontForText(String text, int style, int size) {
        return fontForText(text, new Font("Segoe UI", style, size));
    }

    public static String firstCodePoint(String text) {
        if (text == null || text.isEmpty()) return "?";
        return text.substring(0, text.offsetByCodePoints(0, 1));
    }

    private static final Pattern GRAPHEME = Pattern.compile("\\X");

    static String shortPreview(String text, int limit) {
        if (text == null) return "";
        if (text.length() <= limit) return text;
        Matcher symbols = GRAPHEME.matcher(text);
        for (int i = 0; i < limit; i++) {
            if (!symbols.find()) return text;
        }
        return symbols.find() ? text.substring(0, symbols.start()) + "..." : text;
    }

    static String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    public static Color[] getAvatarGradient(String name) {
        if (name == null || name.isEmpty()) return AVATAR_GRADIENTS[0];
        int hash = Math.abs(name.hashCode());
        return AVATAR_GRADIENTS[hash % AVATAR_GRADIENTS.length];
    }

    public static void drawRoundedCard(Graphics2D g2, int x, int y, int width, int height, int radius, Color bg, Color border) {
        enableAntialiasing(g2);
        if (bg != null) {
            g2.setColor(bg);
            g2.fill(new RoundRectangle2D.Float(x, y, width, height, radius, radius));
        }
        if (border != null) {
            g2.setColor(border);
            g2.setStroke(new BasicStroke(1f));
            g2.draw(new RoundRectangle2D.Float(x, y, width - 1, height - 1, radius, radius));
        }
    }
}

