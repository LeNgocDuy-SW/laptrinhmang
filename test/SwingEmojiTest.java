package test;

import client.ui.MessageBubblePanel;
import client.ui.UIUtils;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import javax.swing.*;

/** Run on Windows with java -Djava.awt.headless=true -cp . test.SwingEmojiTest */
public class SwingEmojiTest {
    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static <T> T find(Container parent, Class<T> type, java.util.function.Predicate<T> matches) {
        for (Component child : parent.getComponents()) {
            if (type.isInstance(child) && matches.test(type.cast(child))) return type.cast(child);
            if (child instanceof Container) {
                T result = find((Container) child, type, matches);
                if (result != null) return result;
            }
        }
        return null;
    }

    private static MessageBubblePanel bubble(String content) {
        return new MessageBubblePanel("Mai", "USER", "12:00", content, false, false, false);
    }

    private static void layout(Container parent) {
        parent.doLayout();
        for (Component child : parent.getComponents()) {
            if (child instanceof Container) layout((Container) child);
        }
    }

    private static void testEmoji() {
        String text = "Tiếng Việt có dấu 🥹🥰🥳🤩🤯 🧹 ❤️";
        Font input = UIUtils.emojiFont(Font.PLAIN, 14);
        check(input.canDisplayUpTo(text) == -1, "Missing emoji or Vietnamese letters in input");
        // An earlier Dialog fallback painted all six symbols as the same square.
        Set<Integer> rasters = new HashSet<>();
        for (String symbol : new String[]{"🥹", "🥰", "🥳", "🤩", "🤯", "🧹"}) {
            JLabel label = new JLabel(symbol);
            label.setFont(UIUtils.fontForText(symbol, Font.PLAIN, 24));
            label.setSize(64, 48);
            BufferedImage image = new BufferedImage(64, 48, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = image.createGraphics();
            label.paint(g);
            g.dispose();
            int[] pixels = image.getRGB(0, 0, 64, 48, null, 0, 64);
            check(Arrays.stream(pixels).anyMatch(p -> p != 0) && rasters.add(Arrays.hashCode(pixels)),
                    "Empty or duplicate emoji rendering for " + symbol);
        }
        String quote = "a".repeat(47) + "🥹";
        MessageBubblePanel message = bubble("[[REPLY|Mai|" + quote + "abc]]" + text.repeat(5));
        message.setSize(650, message.getPreferredSize().height);
        layout(message);
        JTextArea area = find(message, JTextArea.class, a -> true);
        check(area != null && area.getFont().canDisplayUpTo(area.getText()) == -1, "Missing glyph in bubble");
        check(area.getHeight() >= area.getPreferredSize().height, "Wrapped emoji clipped in bubble");
        check(find(message, JLabel.class, l -> l.getText() != null && l.getText().contains(quote + "...")) != null,
                "Reply preview split an emoji");
    }

    private static void testStickers() {
        for (String path : new String[]{"web/stickers/pusheen/144884739019126.gif",
                "/stickers/pusheen/144884739019126.gif", "/stickers/pusheen_eats/554423661312155.gif"}) {
            MessageBubblePanel message = bubble("[[STICKER|" + path + "|Chào bạn]]");
            JLabel image = find(message, JLabel.class, l -> l.getIcon() != null);
            check(image != null && image.getIcon().getIconWidth() > 0, "Missing sticker " + path);
        }
        MessageBubblePanel missing = bubble("[[STICKER|/stickers/missing.gif|Xin chào]]");
        check(find(missing, JLabel.class, l -> "[Sticker] Xin chào".equals(l.getText())) != null,
                "Show a caption when the GIF is unavailable");
    }

    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            testEmoji();
            testStickers();
        });
        System.out.println("[PASS] Swing emoji, Vietnamese text, wrapping, quotes and sticker paths");
    }
}
