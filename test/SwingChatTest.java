package test;

import client.network.SocketClient;
import client.ui.ChatRoomFrame;
import client.ui.GroupItemPanel;
import client.ui.MessageBubblePanel;
import common.ChatGroup;
import common.MessagePacket;
import common.User;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.*;

/** Exercises the real chat window without showing it, connecting to a server or touching the database. */
public class SwingChatTest {
    private static final String ROOM = "Nhóm Lập trình mạng";
    private static final class TestClient extends SocketClient {
        String sent;
        @Override public boolean isConnected() { return true; }
        @Override public void sendGroupMessage(String group, String text) { sent = "group/" + group + "/" + text; }
        @Override public void sendPrivateMessage(String user, String text) { sent = "dm/" + user + "/" + text; }
    }
    private static final TestClient socket = new TestClient();
    private static ChatRoomFrame frame;

    private static <T> void collect(Container parent, Class<T> type, List<T> found) {
        for (Component child : parent.getComponents()) {
            if (type.isInstance(child)) found.add(type.cast(child));
            if (child instanceof Container) collect((Container) child, type, found);
        }
    }

    private static <T> List<T> all(Class<T> type) {
        List<T> found = new ArrayList<>();
        collect(frame.getContentPane(), type, found);
        return found;
    }

    private static <T extends JComponent> T find(Class<T> type, String name) {
        return all(type).stream().filter(c -> name.equals(c.getAccessibleContext().getAccessibleName()))
                .findFirst().orElseThrow(() -> new AssertionError("Missing control: " + name));
    }

    private static void open(String name) {
        find(GroupItemPanel.class, name).getActionMap().get("open").actionPerformed(null);
    }

    private static MessagePacket message(String sender, String content) {
        return new MessagePacket(1, MessagePacket.TYPE_PUBLIC, sender, "USER", "ALL", ROOM, content, "09:15");
    }

    private static void populate() {
        frame = new ChatRoomFrame(socket, "Minh", "USER") {
            // Swing only delivers animated GIF updates to a showing hierarchy.
            @Override public boolean isShowing() { return isDisplayable(); }
        };
        frame.setUndecorated(true);
        frame.setSize(1440, 800);
        frame.addNotify();
        frame.validate();
        frame.onGroupListUpdated(List.of(new ChatGroup(1, ROOM, "", "Lan", "", 5),
                new ChatGroup(2, "23CN1 • Góc học tập", "", "Linh", "", 32),
                new ChatGroup(3, "Câu lạc bộ nhiếp ảnh", "", "An", "", 16)));
        frame.onUserListUpdated(List.of(new User("Minh", "USER", "ACTIVE"), new User("Lan", "USER", "ACTIVE"),
                new User("Khánh An", "USER", "ACTIVE"), new User("Linh", "USER", "ACTIVE"),
                new User("Đức Huy", "USER", "ACTIVE"), new User("Mai Anh", "USER", "ACTIVE")));
        frame.onPrivateMessageReceived("Minh", "Lan", "08:48", "Hẹn gặp ở thư viện nhé");
        frame.onGroupMessageReceived("Câu lạc bộ nhiếp ảnh", "An", "USER", "08:50", "Cuối tuần đi chụp ảnh nhé");
        frame.onPrivateMessageReceived("Minh", "Khánh An", "08:53", "Mình gửi rồi nha");
        frame.onGroupMessageReceived("23CN1 • Góc học tập", "Linh", "USER", "09:01", "Có lịch thi rồi mọi người ơi");
        open(ROOM);
        frame.onGroupMembersUpdated(ROOM, "Lan", List.of(new String[]{"Lan", "1", "0"}, new String[]{"Minh", "1", "0"},
                new String[]{"Khánh An", "1", "0"}, new String[]{"Linh", "1", "0"}, new String[]{"Hà", "0", "0"}));
        frame.onHistoryReceived(ROOM, List.of(message("Lan", "Lịch demo nhóm mình là 8 giờ sáng mai ở phòng máy B2 nhé."),
                message("Minh", "Mình mang laptop, ai có dây HDMI không?"), message("Khánh An", "Mình có đây"),
                message("Khánh An", "Mai mình mang theo cho."), message("Minh", "Cảm ơn An nhé!"),
                message("Lan", "Mọi người xem được nhãn dán này chưa?"),
                message("Lan", "[[STICKER|/stickers/pusheen/144884739019126.gif|Chào bạn]]"),
                message("Linh", "Thấy rồi, mèo dễ thương ghê 😄")));
        frame.onGroupMessageReceived(ROOM, "Minh", "USER", "09:16", "Máy mình cũng thấy rồi!");
        JPopupMenu menu = all(MessageBubblePanel.class).get(0).getComponentPopupMenu();
        ((JMenuItem) menu.getComponent(1)).doClick(0);
    }

    private static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    private static void verify() {
        JTextField input = find(JTextField.class, "Tin nhắn");
        input.setText("Xin chào");
        input.postActionEvent();
        check(("group/" + ROOM + "/Xin chào").equals(socket.sent), "Group send");
        find(JButton.class, "Thành viên").doClick(0);
        frame.validate();
        check(find(JButton.class, "Quay lại danh sách").isShowing(), "Compact details");
        find(JButton.class, "Quay lại danh sách").doClick(0);
        frame.validate();
        check(find(GroupItemPanel.class, ROOM).isShowing(), "Conversation list restored");
        find(JButton.class, "Trả lời").doClick(0);
        input.setText("Đồng ý");
        input.postActionEvent();
        check(socket.sent.startsWith("group/" + ROOM + "/[[REPLY|Lan|") && socket.sent.endsWith("]]Đồng ý"), "Reply");
        find(JButton.class, "Tìm trong đoạn chat (Ctrl+F)").doClick(0);
        find(JTextField.class, "Tìm trong đoạn chat").setText("HDMI");
        check(all(MessageBubblePanel.class).stream().filter(Component::isVisible).count() == 1, "Search");
        find(JButton.class, "Đóng tìm kiếm").doClick(0);
        find(JButton.class, "Chưa đọc").doClick(0);
        check(all(GroupItemPanel.class).stream().filter(Component::isVisible).count() == 2, "Unread filter");
        find(JButton.class, "Tất cả").doClick(0);
        input.setText("Bản nháp");
        open("Lan");
        frame.onHistoryReceived(ROOM, List.of());
        check(input.getText().isEmpty() && all(MessageBubblePanel.class).size() == 1, "Conversation isolation");
        find(JButton.class, "Gửi lượt thích").doClick(0);
        check("dm/Lan/👍".equals(socket.sent), "Private send");
        frame.onPrivateMessageReceived("lan", "Minh", "09:19", "Một người khác");
        check(all(MessageBubblePanel.class).size() == 1, "Distinct usernames");
        open(ROOM);
        check(input.getText().equals("Bản nháp"), "Restoring draft");
    }

    private static BufferedImage render() {
        frame.validate();
        Container root = frame.getContentPane();
        BufferedImage img = new BufferedImage(root.getWidth(), root.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = img.createGraphics();
        root.paint(graphics);
        graphics.dispose();
        return img;
    }

    public static void main(String[] args) throws Exception {
        if (GraphicsEnvironment.isHeadless()) {
            System.out.println("SwingChatTest needs a graphical environment.");
            return;
        }
        UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        try {
            SwingUtilities.invokeAndWait(SwingChatTest::populate);
            for (int width : new int[]{1440, 1050, 760}) {
                SwingUtilities.invokeAndWait(() -> frame.setSize(width, width == 1440 ? 800 : 640));
                SwingUtilities.invokeAndWait(SwingChatTest::render);
                if (args.length > 0) Thread.sleep(250); // Allow the GIF decoder to deliver its first frame.
                SwingUtilities.invokeAndWait(SwingChatTest::render);
                BufferedImage[] image = new BufferedImage[1];
                SwingUtilities.invokeAndWait(() -> {
                    image[0] = render();
                    check(find(JTextField.class, "Tin nhắn").getWidth() >= 140, "Narrow composer");
                    check(find(JButton.class, "Nhóm").getY() == 0, "Wrapped filter");
                    check(all(JTextArea.class).get(0).getWidth() > 250, "Bubble too narrow after resize");
                    check(find(JButton.class, "Tìm kiếm").isShowing() == (width >= 1050), "Details visibility");
                });
                if (args.length > 0) ImageIO.write(image[0], "png", new File(args[0], "swing-chat-" + width + ".png"));
            }
            SwingUtilities.invokeAndWait(SwingChatTest::verify);
            System.out.println("SwingChatTest passed");
        } finally {
            SwingUtilities.invokeAndWait(() -> {
                if (frame != null) frame.dispose();
            });
        }
    }
}
