package client.ui;

import common.ImageMessage;
import common.MessagePacket;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import static client.ui.ChatTheme.*;

/** Renders just the open conversation. Search and media filters operate on loaded messages. */
final class ChatTranscript extends JPanel {
    enum Filter { ALL, PHOTOS, LINKS }
    private final List<Entry> entries = new ArrayList<>();
    private final JPanel messages = column();
    private final JScrollPane scroll = scroll(messages);
    private final JLabel empty = label("", Font.PLAIN, 15, MUTED);
    private final JTextField query = input("Tìm trong đoạn chat");
    private final JPanel search = panel(new BorderLayout(8, 0));
    private final JLabel results = label("", Font.PLAIN, 13, MUTED);
    private final String username;
    private final BiConsumer<String, String> reply;
    private final Consumer<String> pin;
    private Filter filter = Filter.ALL;
    private boolean scrollPending;
    private Dimension lastExtent = new Dimension();

    private static final class Entry {
        final String author, searchText;
        final Filter kind;
        final MessageBubblePanel bubble;
        Entry(String sender, String text, MessageBubblePanel bubble) {
            author = sender;
            this.bubble = bubble;
            String body = ImageMessage.mainContent(text);
            boolean photo = body.startsWith(ImageMessage.PREFIX) || body.startsWith("[[STICKER|");
            String display = photo ? ConversationList.describe(text) : body;
            searchText = (sender + " " + display).toLowerCase(Locale.ROOT);
            kind = photo ? Filter.PHOTOS : searchText.contains("https://") || searchText.contains("http://")
                    ? Filter.LINKS : Filter.ALL;
        }
    }

    ChatTranscript(String username, BiConsumer<String, String> reply, Consumer<String> pin) {
        super(new BorderLayout());
        this.username = username;
        this.reply = reply;
        this.pin = pin;
        setOpaque(false);
        messages.setBorder(new EmptyBorder(6, 0, 10, 0));
        empty.setHorizontalAlignment(SwingConstants.CENTER);
        JPanel stack = panel(new CardLayout());
        stack.add(scroll, "messages");
        stack.add(empty, "empty");
        add(stack);
        search.setBorder(new EmptyBorder(8, 12, 6, 8));
        search.add(searchBox(query));
        JPanel right = panel(new BorderLayout(5, 0));
        right.add(results);
        right.add(iconButton("close", "Đóng tìm kiếm", 18, TEXT, this::closeSearch), BorderLayout.EAST);
        search.add(right, BorderLayout.EAST);
        search.setVisible(false);
        add(search, BorderLayout.NORTH);
        onEdit(query, this::refresh);
        query.registerKeyboardAction(e -> closeSearch(), KeyStroke.getKeyStroke("ESCAPE"), WHEN_FOCUSED);
        scroll.getViewport().addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent event) {
                JViewport viewport = scroll.getViewport();
                Dimension extent = viewport.getExtentSize();
                if (extent.width <= 0 || extent.equals(lastExtent)) return;
                boolean follow = nearBottom() || viewport.getViewPosition().y + lastExtent.height >= messages.getHeight() - 55;
                if (extent.width != lastExtent.width) {
                    for (Entry entry : entries) entry.bubble.setViewportWidth(extent.width);
                }
                lastExtent = extent;
                if (follow) scrollToLast();
            }
        });
        refresh();
    }

    void showSearch(Filter kind) {
        filter = kind;
        search.setVisible(true);
        query.setText("");
        refresh();
        query.requestFocusInWindow();
    }

    private void closeSearch() {
        filter = Filter.ALL;
        search.setVisible(false);
        query.setText("");
        refresh();
        scrollToLast();
    }

    void clear() {
        messages.removeAll();
        entries.clear();
        closeSearch();
    }

    void replace(List<MessagePacket> history) {
        messages.removeAll();
        entries.clear();
        for (MessagePacket message : history) addRow(message);
        refresh();
        scrollToLast();
    }

    void append(MessagePacket message) {
        boolean follow = nearBottom() || username.equals(message.getSender());
        addRow(message);
        refresh();
        if (follow) scrollToLast();
    }

    private void addRow(MessagePacket message) {
        String sender = message.getSender();
        boolean system = MessagePacket.TYPE_SYSTEM.equals(message.getType());
        boolean mine = username.equals(sender);
        String body = message.getContent();
        MessageBubblePanel bubble = new MessageBubblePanel(sender, message.getSenderRole(), message.getTimestamp(),
                body, mine, MessagePacket.TYPE_PRIVATE.equals(message.getType()), system, system ? null : reply);
        if (!system) {
            JPopupMenu menu = popup();
            String snippet = ConversationList.describe(body);
            menuItem(menu, "Trả lời", "reply", () -> reply.accept(sender, snippet));
            menuItem(menu, "Ghim trong phiên này", "pin", () -> pin.accept((mine ? "Bạn" : sender) + "\n" + snippet));
            String text = ImageMessage.mainContent(body);
            if (!text.startsWith(ImageMessage.PREFIX) && !text.startsWith("[[STICKER|")) {
                menuItem(menu, "Sao chép nội dung", "compose", () -> Toolkit.getDefaultToolkit()
                        .getSystemClipboard().setContents(new StringSelection(text), null));
            }
            bubble.setComponentPopupMenu(menu);
        }
        bubble.setViewportWidth(scroll.getViewport().getWidth());
        bubble.setAlignmentX(Component.LEFT_ALIGNMENT);
        entries.add(new Entry(system ? "" : sender, body, bubble));
        messages.add(bubble);
    }

    private void refresh() {
        String keyword = query.getText().strip().toLowerCase(Locale.ROOT);
        int count = 0;
        Entry previous = null;
        boolean follows = false;
        for (Entry entry : entries) {
            boolean show = (filter == Filter.ALL || filter == entry.kind) && entry.searchText.contains(keyword);
            entry.bubble.setVisible(show);
            if (!show) continue;
            boolean same = previous != null && !entry.author.isEmpty() && previous.author.equals(entry.author);
            if (previous != null) previous.bubble.setGrouped(follows, same);
            previous = entry;
            follows = same;
            count++;
        }
        if (previous != null) previous.bubble.setGrouped(follows, false);
        String unit = filter == Filter.PHOTOS ? "ảnh và nhãn dán" : filter == Filter.LINKS ? "liên kết" : "tin nhắn";
        results.setText(count + " " + unit);
        empty.setText(search.isVisible() ? "Không tìm thấy " + unit : "Hãy gửi lời chào đầu tiên!");
        JPanel stack = (JPanel) scroll.getParent();
        ((CardLayout) stack.getLayout()).show(stack, count == 0 ? "empty" : "messages");
        messages.revalidate();
        messages.repaint();
    }

    private boolean nearBottom() {
        JScrollBar bar = scroll.getVerticalScrollBar();
        return bar.getMaximum() - bar.getVisibleAmount() - bar.getValue() < 55;
    }

    private void scrollToLast() {
        if (scrollPending) return;
        scrollPending = true;
        SwingUtilities.invokeLater(() -> {
            scrollPending = false;
            scroll.validate();
            JScrollBar bar = scroll.getVerticalScrollBar();
            bar.setValue(bar.getMaximum());
        });
    }
}
