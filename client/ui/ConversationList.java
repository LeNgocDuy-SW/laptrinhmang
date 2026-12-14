package client.ui;

import common.ChatGroup;
import common.ImageMessage;
import common.MessagePacket;
import common.Protocol;
import common.User;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import static client.ui.ChatTheme.*;

/** Conversation previews are local to this login. Names of groups and people can coincide. */
final class ConversationList extends JPanel {
    private final JPanel rows = column();
    private final JLabel empty = label("", Font.PLAIN, 13, MUTED);
    private final JTextField search = input("Tìm kiếm đoạn chat");
    private final JButton[] filters = new JButton[3];
    private final Map<String, GroupItemPanel> groups = new LinkedHashMap<>();
    private final Map<String, GroupItemPanel> people = new LinkedHashMap<>();
    private final RoomCard home;
    private final Consumer<String> openGroup;
    private final Consumer<String> openPerson;
    private final String username;
    private GroupItemPanel active;
    private int filter;

    ConversationList(String username, Consumer<String> openGroup, Consumer<String> openPerson,
                     Consumer<JButton> options, Consumer<JButton> compose) {
        super(new BorderLayout(0, 6));
        this.openGroup = openGroup;
        this.openPerson = openPerson;
        this.username = username;
        setBackground(PANEL);
        setBorder(new EmptyBorder(12, 8, 8, 8));
        JPanel top = panel(new BorderLayout(0, 13));
        top.setBorder(new EmptyBorder(0, 6, 0, 6));
        JPanel title = panel(new BorderLayout());
        title.add(label("Đoạn chat", Font.BOLD, 24, TEXT));
        JPanel actions = panel(new GridLayout(1, 2, 9, 0));
        JButton more = iconButton("more", "Tùy chọn của " + username, 21, TEXT, null);
        more.setBackground(FIELD);
        more.addActionListener(e -> options.accept(more));
        JButton create = iconButton("compose", "Tin nhắn mới hoặc tham gia nhóm", 21, TEXT, null);
        create.setBackground(FIELD);
        create.addActionListener(e -> compose.accept(create));
        actions.add(more);
        actions.add(create);
        title.add(actions, BorderLayout.EAST);
        top.add(title, BorderLayout.NORTH);
        search.setFont(UIUtils.emojiFont(Font.PLAIN, 14));
        onEdit(search, this::applyFilter);
        top.add(searchBox(search));
        JPanel choices = panel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        String[] labels = {"Tất cả", "Chưa đọc", "Nhóm"};
        for (int i = 0; i < labels.length; i++) {
            int index = i;
            JButton choice = button(labels[i], () -> selectFilter(index));
            choice.setBorder(new EmptyBorder(0, 9, 0, 9));
            choice.setPreferredSize(new Dimension(choice.getPreferredSize().width, 36));
            choices.add(choice);
            filters[i] = choice;
        }
        top.add(choices, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);
        JPanel list = panel(new BorderLayout());
        list.add(rows, BorderLayout.NORTH);
        empty.setBorder(new EmptyBorder(16, 0, 10, 0));
        empty.setVerticalAlignment(SwingConstants.TOP);
        empty.setHorizontalAlignment(SwingConstants.CENTER);
        list.add(empty);
        add(scroll(list));
        home = new RoomCard(Protocol.DEFAULT_GROUP, "", 1, 0, () -> openGroup.accept(Protocol.DEFAULT_GROUP));
        groups.put(Protocol.DEFAULT_GROUP, home);
        rows.add(home);
        selectFilter(0);
        select(Protocol.DEFAULT_GROUP, false);
    }

    private void selectFilter(int index) {
        filter = index;
        for (int i = 0; i < filters.length; i++) {
            filters[i].setBackground(i == index ? ACTIVE : CLEAR);
            filters[i].setForeground(i == index ? LIGHT_BLUE : TEXT);
        }
        applyFilter();
    }

    private void applyFilter() {
        String text = search.getText().trim().toLowerCase(Locale.ROOT);
        boolean any = false;
        for (Component child : rows.getComponents()) {
            GroupItemPanel row = (GroupItemPanel) child;
            String name = row.getGroupName();
            boolean visible = name.toLowerCase(Locale.ROOT).contains(text) && (filter != 1 || row.getBadgeCount() > 0)
                    && (filter != 2 || groups.get(name) == row);
            row.setVisible(visible);
            any |= visible;
        }
        empty.setText(filter == 1 && text.isEmpty() ? "Bạn đã đọc hết tin nhắn" : "Không tìm thấy đoạn chat");
        empty.setVisible(!any);
        rows.revalidate();
        rows.repaint();
    }

    void updateGroups(List<ChatGroup> list) {
        Map<String, GroupItemPanel> old = new LinkedHashMap<>(groups);
        old.remove(Protocol.DEFAULT_GROUP);
        for (ChatGroup group : list) {
            String name = group.getGroupName();
            if (Protocol.DEFAULT_GROUP.equals(name)) continue;
            old.remove(name);
            GroupItemPanel row = groups.get(name);
            if (row == null) {
                row = new GroupItemPanel(name, "", 0, () -> openGroup.accept(name));
                groups.put(name, row);
                rows.add(row, groups.size() - 1);
            }
            row.setSubtitle(group.getMemberCount() + " thành viên");
        }
        old.forEach((name, row) -> {
            rows.remove(row);
            groups.remove(name);
        });
        applyFilter();
    }

    private GroupItemPanel person(String name) {
        return people.computeIfAbsent(name, unused -> {
            GroupItemPanel row = new GroupItemPanel(name, "Ngoại tuyến", 0, () -> openPerson.accept(name));
            row.setPrivateChat(true);
            rows.add(row);
            return row;
        });
    }

    void updatePeople(List<User> online) {
        home.setOnlineCount(online.size());
        for (GroupItemPanel row : people.values()) {
            row.setOnline(false);
            row.setSubtitle("Ngoại tuyến");
        }
        for (User user : online) {
            if (username.equalsIgnoreCase(user.getUsername())) continue;
            GroupItemPanel row = person(user.getUsername());
            row.setOnline(true);
            row.setSubtitle("Đang hoạt động");
        }
        applyFilter();
    }

    void select(String name, boolean direct) {
        if (active != null) active.setSelected(false);
        active = direct ? person(name) : groups.get(name);
        if (active != null) {
            active.setSelected(true);
            active.setBadgeCount(0);
        }
        applyFilter();
    }

    void setGroupOnline(String name, boolean online) {
        GroupItemPanel row = groups.get(name);
        if (row != null) row.setOnline(online);
    }

    void clearPreview(String name) {
        GroupItemPanel row = groups.get(name);
        if (row != null) row.setPreview(null);
    }

    static String describe(String content) {
        String body = ImageMessage.mainContent(content);
        if (body.startsWith(ImageMessage.PREFIX)) return "Đã gửi một ảnh";
        if (body.startsWith("[[STICKER|")) return "Đã gửi một nhãn dán";
        return UIUtils.shortPreview(body, 80);
    }

    void preview(String name, MessagePacket message, boolean incoming, boolean notify) {
        boolean direct = MessagePacket.TYPE_PRIVATE.equals(message.getType());
        String sender = message.getSender();
        GroupItemPanel row = direct ? person(name) : groups.get(name);
        if (row == null) return;
        boolean mine = sender.equals(username);
        String who = mine ? "Bạn: " : direct ? "" : sender + ": ";
        row.setPreview(who + describe(message.getContent()), message.getTimestamp());
        if (incoming) {
            if (!mine && row != active && notify) row.setBadgeCount(row.getBadgeCount() + 1);
            rows.setComponentZOrder(row, 0);
        }
        applyFilter();
    }
}
