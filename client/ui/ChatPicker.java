package client.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.function.Consumer;

/** Emoji are inserted at the caret. Selecting a sticker sends it immediately. */
final class ChatPicker {
    private static final String[] TABS = {"Pusheen", "Emoji", "Cảm xúc", "Đồ ăn"};
    private static final String[] EMOJIS = {
            "😀", "😂", "🥹", "😍", "🥰", "😎",
            "🥳", "🤩", "🤔", "😭", "😡", "🤯",
            "👍", "👎", "👏", "🙏", "🤝", "✌️",
            "❤️", "💔", "🔥", "⭐", "🎉", "🚀",
            "💯", "👀", "☕", "🍕", "🎵", "✨"
    };
    private static final String[][] REACTIONS = {
            {"👋", "Xin chào!"}, {"😂", "Cười xỉu"}, {"❤️", "Yêu quá!"}, {"👍", "Quá chuẩn"},
            {"🔥", "Cháy quá"}, {"🚀", "Chốt đơn!"}, {"😢", "Buồn ghê"}, {"🌙", "Ngủ ngon"},
            {"🙏", "Cảm ơn!"}, {"⭐", "Tuyệt vời"}, {"👀", "Hóng biến"}, {"🎉", "Chúc mừng"}
    };
    private static final String[][] PUSHEEN = {
            {"144884739019126", "Chào bạn"}, {"144884755685791", "Đang ngồi"},
            {"144884765685790", "Chơi cuộn len"}, {"144884775685789", "Cán bột"},
            {"144884792352454", "Chạm tay"}, {"144884805685786", "Sinh nhật"},
            {"144884815685785", "Ngượng ngùng"}, {"144884825685784", "Mỉm cười"},
            {"144884835685783", "Nghiêng đầu"}, {"144884852352448", "Trong hộp"},
            {"144884865685780", "Làm việc"}, {"144884879019112", "Cực ngầu"},
            {"144884895685777", "Nằm nghỉ"}, {"144884905685776", "Chơi nhạc"},
            {"144884925685774", "Bánh donut"}, {"144884955685771", "Quý ông"},
            {"144884992352434", "Ăn nhẹ"}, {"144885022352431", "Mừng rỡ"},
            {"144885035685763", "Thả tim"}, {"144885045685762", "Vui vẻ"},
            {"144885055685761", "Mèo tròn"}, {"144885069019093", "Lăn một vòng"},
            {"144885089019091", "Ăn mì"}, {"144885099019090", "Chơi đàn"},
            {"144885112352422", "Ăn pizza"}, {"144885129019087", "Bắp rang"},
            {"144885145685752", "Đọc sách"}, {"144885159019084", "Rơi nước mắt"},
            {"144885172352416", "Ngạc nhiên"}, {"144885185685748", "Lướt đi"},
            {"144885195685747", "Đứng dậy"}, {"144885209019079", "Ngủ ngon"},
            {"144885225685744", "Lăn ra sàn"}, {"144885242352409", "Lấp lánh"},
            {"144885252352408", "Không nói nên lời"}, {"144885262352407", "Tròn mắt"},
            {"144885275685739", "Ăn sushi"}, {"144885299019070", "Ngước nhìn"},
            {"144885315685735", "Nhún nhảy"}, {"144885325685734", "Tập thể dục"},
            {"144885335685733", "Tập viết"}, {"144885349019065", "Kỳ lân cầu vồng"}
    };
    private static final String[][] PUSHEEN_EATS = {
            {"554423661312155", "Chia sẻ sữa"}, {"554423671312154", "Cùng ăn bánh"},
            {"554423684645486", "Bánh quy"}, {"554423694645485", "Mới ra lò"},
            {"554423717978816", "Ăn bánh quy"}, {"554423744645480", "Bánh kem"},
            {"554423757978812", "Chảy nước miếng"}, {"554423771312144", "Giao đồ ăn"},
            {"554423787978809", "Hộp cơm"}, {"554423801312141", "Bánh kếp"},
            {"554423821312139", "Uống nước"}, {"554423831312138", "Mì Ý"},
            {"554423847978803", "Xem phim"}, {"554423861312135", "Đi mua sắm"},
            {"554423881312133", "Hộp đồ ăn"}, {"554423891312132", "Tô mì"},
            {"554423914645463", "Canh nóng"}, {"554423931312128", "Úp mì"},
            {"554423944645460", "Miếng pizza"}, {"554423957978792", "Đĩa rau"}
    };

    private final JPopupMenu popup = ChatTheme.popup();
    private final JTextField input;
    private final Consumer<String> send;
    private final JButton[] tabs = new JButton[TABS.length];
    private final JPanel content = ChatTheme.panel(new BorderLayout(0, 8));
    private final JScrollPane scroll = ChatTheme.scroll(null);

    static JPopupMenu create(JTextField input, Consumer<String> send, int tabIndex) {
        return new ChatPicker(input, send, tabIndex).popup;
    }

    private ChatPicker(JTextField input, Consumer<String> send, int tabIndex) {
        this.input = input;
        this.send = send;
        popup.getAccessibleContext().setAccessibleName("Emoji và nhãn dán");
        content.setPreferredSize(new Dimension(340, 288));
        content.setBorder(new EmptyBorder(3, 3, 3, 3));
        JPanel bar = ChatTheme.panel(new GridLayout(1, TABS.length, 2, 0));
        for (int i = 0; i < tabs.length; i++) {
            int index = i;
            JButton tab = ChatTheme.button(TABS[i], () -> showTab(index));
            tab.setBorder(null);
            tab.setFont(UIUtils.fontForText(TABS[i], Font.BOLD, 13));
            tab.setPreferredSize(new Dimension(80, 34));
            tabs[i] = tab;
            bar.add(tab);
        }
        tabs[3].setToolTipText("Pusheen Eats");
        content.add(bar, BorderLayout.NORTH);
        content.add(scroll, BorderLayout.CENTER);
        popup.add(content);
        showTab(tabIndex >= 0 && tabIndex < TABS.length ? tabIndex : 0);
    }

    private void showTab(int index) {
        for (int i = 0; i < tabs.length; i++) {
            boolean selected = index == i;
            tabs[i].setSelected(selected);
            tabs[i].setBackground(selected ? ChatTheme.ACTIVE : ChatTheme.CLEAR);
            tabs[i].setForeground(selected ? ChatTheme.LIGHT_BLUE : ChatTheme.MUTED);
        }
        // Build only the visible pack so opening Emoji never decodes GIFs.
        JPanel grid = ChatTheme.panel(new GridLayout(0, index == 1 ? 6 : 4, 2, 2));
        grid.getAccessibleContext().setAccessibleName(TABS[index]);
        if (index == 1) {
            for (String emoji : EMOJIS) {
                JButton button = tile(emoji, 46, () -> input.replaceSelection(emoji));
                button.setText(emoji);
                button.setFont(UIUtils.emojiFont(Font.PLAIN, 25));
                grid.add(button);
            }
        } else if (index == 2) {
            for (String[] reaction : REACTIONS) {
                String symbol = reaction[0], caption = reaction[1];
                JButton button = sticker(symbol, caption);
                button.setLayout(new BorderLayout());
                button.setBorder(new EmptyBorder(5, 0, 9, 0));
                JLabel emoji = new JLabel(symbol, JLabel.CENTER);
                emoji.setFont(UIUtils.emojiFont(Font.PLAIN, 29));
                emoji.setForeground(ChatTheme.TEXT);
                JLabel label = ChatTheme.label(caption, Font.PLAIN, 12, ChatTheme.TEXT);
                label.setHorizontalAlignment(JLabel.CENTER);
                button.add(emoji, BorderLayout.CENTER);
                button.add(label, BorderLayout.SOUTH);
                grid.add(button);
            }
        } else {
            String folder = index == 0 ? "/stickers/pusheen/" : "/stickers/pusheen_eats/";
            for (String[] item : index == 0 ? PUSHEEN : PUSHEEN_EATS) {
                String path = folder + item[0] + ".gif";
                JButton button = sticker(path, item[1]);
                ImageIcon icon = StickerImages.thumbnail(StickerImages.load(path), 66);
                if (icon != null) button.setIcon(icon);
                else button.setText(item[1]);
                grid.add(button);
            }
        }
        scroll.setViewportView(grid);
        scroll.getViewport().setViewPosition(new Point());
    }

    private JButton sticker(String value, String caption) {
        return tile(caption, 78, () -> send.accept("[[STICKER|" + value + "|" + caption + "]]"));
    }

    private JButton tile(String name, int height, Runnable choose) {
        JButton button = ChatTheme.button("", () -> {
            choose.run();
            popup.setVisible(false);
            input.requestFocusInWindow();
        });
        button.setBackground(ChatTheme.CLEAR);
        button.setBorder(null);
        button.setPreferredSize(new Dimension(height, height));
        button.setToolTipText(name);
        button.getAccessibleContext().setAccessibleName(name);
        return button;
    }
}
