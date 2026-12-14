package client.ui;

import client.network.ChatEventListener;
import client.network.SocketClient;
import common.ChatGroup;
import common.MessagePacket;
import common.Protocol;
import common.User;
import java.io.File;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;
import static client.ui.ChatTheme.*;

/** The three chat panes share one socket and one selected conversation. */
public class ChatRoomFrame extends JFrame implements ChatEventListener {
    private final SocketClient socketClient;
    private final String currentUsername, currentRole;
    private String activeRoom = Protocol.DEFAULT_GROUP;
    private String activeGroupCreator = "";
    private String privateChatTarget;
    private boolean isMuted;
    private final Set<String> unlockedGroups = new HashSet<>();
    private List<User> onlineUsers = new ArrayList<>();
    private List<String[]> groupMembers = new ArrayList<>();
    private final Map<String, List<MessagePacket>> directMessages = new HashMap<>();
    private final Map<String, String> pins = new HashMap<>();
    private final Map<String, String> drafts = new HashMap<>();
    private final Set<String> quietChats = new HashSet<>();
    private final ConversationList conversations;
    private final ChatTranscript transcript;
    private final JPanel center = rounded(PANEL, 16, new BorderLayout());
    private final JPanel details = rounded(PANEL, 16, new BorderLayout());
    private final JPanel chatAvatar = panel(new GridBagLayout());
    private final JPanel detailAvatar = panel(new GridBagLayout());
    private final JLabel lblChatTitle = label("", Font.BOLD, 17, TEXT);
    private final JLabel lblChatSubtitle = label("", Font.PLAIN, 13, MUTED);
    private final JLabel detailName = label("", Font.BOLD, 18, TEXT);
    private final JLabel detailStatus = label("", Font.PLAIN, 13, MUTED);
    private final JPanel members = column();
    private final JPanel leaderControls = column();
    private final JLabel groupCreator = label("", Font.PLAIN, 13, MUTED);
    private final JButton notifications = iconButton("bell", "Tắt thông báo", 21, TEXT, this::toggleNotifications);
    private final JLabel notificationCaption = label("Tắt thông báo", Font.PLAIN, 12, TEXT);
    private final JPanel pinBar = panel(new BorderLayout(12, 0));
    private final JLabel pinSender = label("", Font.PLAIN, 12, MUTED);
    private final JLabel pinContent = label("", Font.BOLD, 13, TEXT);
    private final JPanel replyPreviewBar = panel(new BorderLayout(8, 0));
    private final JLabel lblReplyPreview = label("", Font.PLAIN, 13, TEXT);
    private String replyTargetSender, replyTargetSnippet;
    private final JTextField txtChatInput = input("Tin nhắn");
    private final JButton btnSend = iconButton("like", "Gửi lượt thích", 23, ACCENT, null);
    private final JButton btnAttach = iconButton("photo", "Gửi ảnh JPG, PNG, GIF (tối đa 2 MB)", 22, ACCENT, this::sendFileAttachment);
    private final JButton memberButton = iconButton("users", "Thành viên", 21, ACCENT, this::showMembers);
    private final JButton infoButton = iconButton("info", "Thông tin đoạn chat", 22, ACCENT, this::toggleDetails);
    private final JButton backButton = iconButton("back", "Quay lại danh sách", 21, TEXT, this::toggleDetails);
    private JButton memberSection;
    private JScrollPane detailScroll;
    private Boolean showDetails;

    public ChatRoomFrame(SocketClient socketClient, String username, String role) {
        super("Đoạn chat — " + username);
        this.socketClient = socketClient;
        currentUsername = username;
        currentRole = role;
        unlockedGroups.add(Protocol.DEFAULT_GROUP);
        conversations = new ConversationList(username, this::onSelectGroup, this::switchToPrivateChat,
                this::showOptionsMenu, this::showAddGroupPopup);
        transcript = new ChatTranscript(username, this::setReplyTarget, this::pinMessage);
        initComponents();
        refreshMembersUI();
        if (socketClient != null) {
            socketClient.setEventListener(this);
            socketClient.requestUserList();
            socketClient.requestGroupList();
            socketClient.requestHistory(activeRoom);
            socketClient.requestGroupMembers(activeRoom);
        }
    }

    private void initComponents() {
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent event) { doLogout(); }
            @Override public void windowOpened(WindowEvent event) { txtChatInput.requestFocusInWindow(); }
        });
        JPanel root = new JPanel(new BorderLayout(14, 0)) {
            private int lastWidth;
            @Override public void doLayout() {
                if (lastWidth != getWidth()) {
                    lastWidth = getWidth();
                    arrangePanes();
                }
                super.doLayout();
            }
        };
        root.setBackground(BACKDROP);
        root.setBorder(new EmptyBorder(0, 0, 0, 12));
        root.add(conversations, BorderLayout.WEST);
        center.add(createHeader(), BorderLayout.NORTH);
        center.add(transcript);
        center.add(createComposer(), BorderLayout.SOUTH);
        root.add(withGutter(center));
        createDetails();
        JPanel right = withGutter(details);
        root.add(right, BorderLayout.EAST);
        setContentPane(root);
        setMinimumSize(new Dimension(760, 530));
        Rectangle desktop = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.min(1440, desktop.width), Math.min(860, desktop.height));
        setLocationRelativeTo(null);
        arrangePanes();
        getRootPane().registerKeyboardAction(e -> searchMessages(), KeyStroke.getKeyStroke("control F"), JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    private JPanel withGutter(JPanel child) {
        JPanel wrap = panel(new BorderLayout());
        wrap.setBorder(new EmptyBorder(12, 0, 12, 0));
        wrap.add(child);
        return wrap;
    }

    private void arrangePanes() {
        int w = getContentPane().getWidth();
        if (w == 0) w = getWidth();
        boolean open = showDetails == null ? w >= 1050 : showDetails;
        boolean compact = open && w < 1000;
        conversations.setVisible(!compact);
        conversations.setPreferredSize(new Dimension(Math.max(272, Math.min(430, w * 23 / 100)), 1));
        Container right = details.getParent();
        right.setPreferredSize(new Dimension(Math.max(282, Math.min(455, w * 24 / 100)), 1));
        right.setVisible(open);
        backButton.setVisible(compact);
        infoButton.setBackground(open ? ACTIVE : CLEAR);
        getContentPane().revalidate();
        getContentPane().repaint();
    }

    private void toggleDetails() {
        showDetails = !details.getParent().isVisible();
        arrangePanes();
    }

    private JPanel createHeader() {
        JPanel stack = panel(new BorderLayout());
        JPanel header = panel(new BorderLayout(10, 0));
        header.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, DIVIDER),
                new EmptyBorder(11, 15, 11, 12)));
        JPanel left = panel(new BorderLayout(5, 0));
        left.add(backButton, BorderLayout.WEST);
        left.add(chatAvatar);
        header.add(left, BorderLayout.WEST);
        JPanel title = panel(new GridLayout(2, 1));
        title.add(lblChatTitle);
        title.add(lblChatSubtitle);
        header.add(title);
        JPanel buttons = panel(new FlowLayout(FlowLayout.RIGHT, 4, 3));
        buttons.add(iconButton("search", "Tìm trong đoạn chat (Ctrl+F)", 21, ACCENT, this::searchMessages));
        buttons.add(memberButton);
        buttons.add(infoButton);
        header.add(buttons, BorderLayout.EAST);
        stack.add(header, BorderLayout.NORTH);
        pinBar.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, DIVIDER),
                new EmptyBorder(6, 16, 6, 12)));
        pinBar.add(new JLabel(ChatIcon.icon("pin", 21, MUTED)), BorderLayout.WEST);
        JPanel content = panel(new GridLayout(2, 1));
        content.add(pinSender);
        content.add(pinContent);
        pinBar.add(content);
        pinBar.add(iconButton("close", "Bỏ ghim", 17, MUTED, () -> pinMessage(null)), BorderLayout.EAST);
        pinBar.setVisible(false);
        stack.add(pinBar);
        return stack;
    }

    private JPanel createComposer() {
        JPanel bottom = panel(new BorderLayout(0, 8));
        bottom.setBorder(new EmptyBorder(10, 8, 12, 10));
        replyPreviewBar.setBorder(new EmptyBorder(0, 10, 0, 2));
        replyPreviewBar.add(new JLabel(ChatIcon.icon("reply", 18, LIGHT_BLUE)), BorderLayout.WEST);
        replyPreviewBar.add(lblReplyPreview);
        replyPreviewBar.add(iconButton("close", "Hủy trả lời", 18, MUTED, this::clearReplyState), BorderLayout.EAST);
        replyPreviewBar.setVisible(false);
        bottom.add(replyPreviewBar, BorderLayout.NORTH);
        JPanel line = panel(new BorderLayout(6, 0));
        JPanel actions = panel(new GridLayout(1, 0, 0, 0));
        JButton plus = iconButton("plus", "Thêm vào đoạn chat", 22, ACCENT, null);
        plus.addActionListener(e -> {
            JPopupMenu menu = popup();
            menuItem(menu, "Gửi ảnh", "photo", this::sendFileAttachment);
            menuItem(menu, "Nhãn dán", "sticker", () -> showPicker(0));
            menuItem(menu, "Cảm xúc nhanh", "smile", () -> showPicker(2));
            menu.show(plus, 0, -menu.getPreferredSize().height - 6);
        });
        actions.add(plus);
        actions.add(btnAttach);
        actions.add(iconButton("sticker", "Nhãn dán", 22, ACCENT, () -> showPicker(0)));
        actions.add(iconButton("gif", "Ảnh GIF", 23, ACCENT, () -> showPicker(3)));
        line.add(actions, BorderLayout.WEST);
        JPanel pill = rounded(new Color(0x343537), 40, new BorderLayout(4, 0));
        pill.setPreferredSize(new Dimension(100, 40));
        pill.setBorder(new EmptyBorder(0, 14, 0, 3));
        pill.add(txtChatInput);
        pill.add(iconButton("smile", "Biểu tượng cảm xúc", 22, ACCENT, () -> showPicker(1)), BorderLayout.EAST);
        line.add(pill);
        line.add(btnSend, BorderLayout.EAST);
        bottom.add(line);
        onEdit(txtChatInput, () -> {
            boolean blank = txtChatInput.getText().isBlank();
            setIcon(btnSend, blank ? "like" : "send", blank ? "Gửi lượt thích" : "Gửi tin nhắn", 23, ACCENT);
        });
        btnSend.addActionListener(e -> {
            if (txtChatInput.getText().isBlank()) sendFormattedContent("👍");
            else performSendMessage();
        });
        txtChatInput.addActionListener(e -> performSendMessage());
        txtChatInput.registerKeyboardAction(e -> clearReplyState(), KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_FOCUSED);
        return bottom;
    }

    private void searchMessages() { transcript.showSearch(ChatTranscript.Filter.ALL); }

    private void showPicker(int tab) {
        JPopupMenu picker = ChatPicker.create(txtChatInput, this::sendFormattedContent, tab);
        Dimension size = picker.getPreferredSize();
        picker.show(btnSend, btnSend.getWidth() - size.width, -size.height - 6);
    }

    private void createDetails() {
        JPanel body = panel(new BorderLayout(0, 20));
        body.setBorder(new EmptyBorder(20, 10, 14, 10));
        JPanel profile = panel(new BorderLayout(0, 9));
        profile.add(detailAvatar, BorderLayout.NORTH);
        JPanel description = panel(new BorderLayout(0, 3));
        detailName.setHorizontalAlignment(SwingConstants.CENTER);
        detailStatus.setHorizontalAlignment(SwingConstants.CENTER);
        description.add(detailName, BorderLayout.NORTH);
        description.add(detailStatus);
        profile.add(description);
        JPanel shortcuts = panel(new FlowLayout(FlowLayout.CENTER, 6, 0));
        shortcuts.setBorder(new EmptyBorder(9, 0, 6, 0));
        shortcuts.add(shortcut(notifications, notificationCaption));
        shortcuts.add(shortcut(iconButton("search", "Tìm kiếm", 21, TEXT, this::searchMessages),
                label("Tìm kiếm", Font.PLAIN, 12, TEXT)));
        profile.add(shortcuts, BorderLayout.SOUTH);
        body.add(profile, BorderLayout.NORTH);
        JPanel sections = column();
        JPanel info = column();
        groupCreator.setBorder(new EmptyBorder(6, 12, 9, 6));
        groupCreator.setAlignmentX(Component.LEFT_ALIGNMENT);
        info.add(groupCreator);
        info.add(rowButton("Tìm trong đoạn chat", "search", this::searchMessages));
        addSection(sections, "Thông tin về đoạn chat", info);
        JPanel customize = column();
        customize.add(rowButton("Tạo nhóm mới", "users", this::createGroup));
        customize.add(rowButton("Tham gia bằng mã", "join", this::joinGroup));
        leaderControls.add(rowButton("Đổi mã PIN nhóm", "key", this::changePin));
        leaderControls.add(rowButton("Xóa lịch sử nhóm", "trash", this::clearGroup));
        JButton remove = rowButton("Giải tán nhóm", "trash", this::deleteGroup);
        remove.setForeground(DANGER);
        leaderControls.add(remove);
        leaderControls.setAlignmentX(Component.LEFT_ALIGNMENT);
        customize.add(leaderControls);
        addSection(sections, "Tùy chỉnh đoạn chat", customize);
        memberSection = addSection(sections, "Thành viên trong đoạn chat", members);
        JPanel media = column();
        media.add(rowButton("Ảnh và nhãn dán", "photo", () -> transcript.showSearch(ChatTranscript.Filter.PHOTOS)));
        media.add(rowButton("Liên kết", "link", () -> transcript.showSearch(ChatTranscript.Filter.LINKS)));
        addSection(sections, "Ảnh, nhãn dán và liên kết", media);
        JPanel privacy = column();
        privacy.add(rowButton("Đổi mật khẩu", "key", this::changePassword));
        privacy.add(rowButton("Đăng xuất", "logout", this::doLogout));
        addSection(sections, "Tài khoản và quyền riêng tư", privacy);
        body.add(sections);
        JPanel content = panel(new BorderLayout());
        content.add(body, BorderLayout.NORTH);
        detailScroll = scroll(content);
        details.add(detailScroll);
    }

    private JPanel shortcut(JButton button, JLabel caption) {
        JPanel area = panel(new BorderLayout(0, 4));
        area.setPreferredSize(new Dimension(94, 63));
        JPanel circle = panel(new GridBagLayout());
        button.setPreferredSize(new Dimension(39, 39));
        button.setBackground(FIELD);
        circle.add(button);
        area.add(circle);
        caption.setHorizontalAlignment(SwingConstants.CENTER);
        area.add(caption, BorderLayout.SOUTH);
        return area;
    }

    private JButton addSection(JPanel sections, String text, JPanel content) {
        JButton heading = button("", null);
        heading.getAccessibleContext().setAccessibleName(text);
        heading.setBackground(CLEAR);
        heading.setPreferredSize(new Dimension(100, 45));
        heading.setMaximumSize(new Dimension(Integer.MAX_VALUE, 45));
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        heading.setLayout(new BorderLayout(6, 0));
        heading.add(label(text, Font.BOLD, 15, TEXT));
        JLabel arrow = new JLabel(ChatIcon.icon("chevron-right", 16, TEXT));
        heading.setBorder(new EmptyBorder(0, 9, 0, 8));
        heading.add(arrow, BorderLayout.EAST);
        content.setVisible(false);
        content.setAlignmentX(Component.LEFT_ALIGNMENT);
        heading.addActionListener(e -> {
            content.setVisible(!content.isVisible());
            arrow.setIcon(ChatIcon.icon(content.isVisible() ? "chevron-down" : "chevron-right", 16, TEXT));
            sections.revalidate();
            sections.repaint();
        });
        sections.add(heading);
        sections.add(content);
        return heading;
    }

    private void showMembers() {
        if (!details.getParent().isVisible()) toggleDetails();
        if (!members.isVisible()) memberSection.doClick(0);
        SwingUtilities.invokeLater(() -> {
            Rectangle r = SwingUtilities.convertRectangle(memberSection.getParent(), memberSection.getBounds(),
                    detailScroll.getViewport().getView());
            detailScroll.getVerticalScrollBar().setValue(r.y);
        });
    }

    private String key(String name, boolean direct) {
        return (direct ? "dm/" : "group/") + name;
    }

    private String currentKey() {
        return privateChatTarget == null ? key(activeRoom, false) : key(privateChatTarget, true);
    }

    private void toggleNotifications() {
        if (!quietChats.add(currentKey())) quietChats.remove(currentKey());
        updateNotificationButton();
    }

    private void updateNotificationButton() {
        boolean muted = quietChats.contains(currentKey());
        notificationCaption.setText(muted ? "Bật thông báo" : "Tắt thông báo");
        setIcon(notifications, muted ? "bell-off" : "bell", (muted ? "Bật" : "Tắt")
                + " huy hiệu tin mới trong phiên này", 21, muted ? LIGHT_BLUE : TEXT);
    }

    private void pinMessage(String preview) {
        if (preview == null) pins.remove(currentKey());
        else pins.put(currentKey(), preview);
        updatePin();
    }

    private void updatePin() {
        String pin = pins.get(currentKey());
        pinBar.setVisible(pin != null);
        if (pin == null) return;
        String[] parts = pin.split("\n", 2);
        pinSender.setText(parts[0]);
        pinSender.setFont(UIUtils.fontForText(parts[0], Font.PLAIN, 12));
        pinContent.setText(parts[1]);
        pinContent.setToolTipText(parts[1]);
        pinContent.setFont(UIUtils.fontForText(parts[1], Font.BOLD, 13));
    }

    private void refreshMembersUI() {
        members.removeAll();
        boolean direct = privateChatTarget != null;
        String title = direct ? privateChatTarget : activeRoom;
        int count = 0;
        if (!direct && !groupMembers.isEmpty()) {
            for (String[] entry : groupMembers) {
                boolean online = "1".equals(entry[1]);
                boolean muted = "1".equals(entry[2]);
                if (online) count++;
                User member = new User(entry[0], Protocol.ROLE_USER, muted ? Protocol.STATUS_MUTED : Protocol.STATUS_ACTIVE);
                member.setOnline(online);
                addMember(member, entry[0].equals(activeGroupCreator));
            }
        } else if (!direct && Protocol.DEFAULT_GROUP.equals(activeRoom)) {
            for (User user : onlineUsers) addMember(user, user.getUsername().equals(activeGroupCreator));
            count = onlineUsers.size();
        }
        boolean online = direct ? isOnline(title) : count > 0;
        String status = direct ? (online ? "Đang hoạt động" : "Ngoại tuyến") : count + " người đang hoạt động";
        lblChatTitle.setFont(UIUtils.fontForText(title, Font.BOLD, 17));
        lblChatTitle.setText(title);
        lblChatTitle.setToolTipText(title);
        lblChatSubtitle.setText(direct || groupMembers.isEmpty() ? status : groupMembers.size() + " thành viên · " + count + " đang hoạt động");
        detailName.setFont(UIUtils.fontForText(title, Font.BOLD, 18));
        detailName.setText(title);
        detailName.setToolTipText(title);
        detailStatus.setText(status);
        groupCreator.setText(direct ? "Tin nhắn riêng với " + title : activeGroupCreator.isEmpty() ? "Nhóm trò chuyện" : "Trưởng nhóm: " + activeGroupCreator);
        groupCreator.setFont(UIUtils.fontForText(groupCreator.getText(), Font.PLAIN, 13));
        memberButton.setVisible(!direct);
        if (direct && members.isVisible()) memberSection.doClick(0);
        memberSection.setVisible(!direct);
        leaderControls.setVisible(!direct && isCurrentGroupLeader());
        if (!direct) conversations.setGroupOnline(title, online);
        setAvatar(chatAvatar, title, 42, direct, online);
        setAvatar(detailAvatar, title, 84, direct, online);
        updateNotificationButton();
        details.revalidate();
        details.repaint();
    }

    private void setAvatar(JPanel holder, String title, int size, boolean direct, boolean online) {
        holder.removeAll();
        holder.add(direct ? new AvatarPanel(title, size, online, true) : AvatarPanel.group(title, size, online));
        holder.revalidate();
        holder.repaint();
    }

    private void addMember(User user, boolean leader) {
        boolean me = user.getUsername().equals(currentUsername);
        MemberItemPanel row = new MemberItemPanel(user, me, leader, () -> showUserActionsPopup(user, user.isMuted()));
        members.add(row);
    }

    private void onSelectGroup(String name) {
        if (!unlockedGroups.contains(name)) {
            new JoinGroupDialog(this, socketClient, name).setVisible(true);
            return;
        }
        if (privateChatTarget == null && activeRoom.equals(name)) return;
        saveDraft();
        activeRoom = name;
        activeGroupCreator = "";
        groupMembers.clear();
        privateChatTarget = null;
        switchConversation(name, false);
        if (socketClient != null) {
            socketClient.requestHistory(name);
            socketClient.requestGroupMembers(name);
        }
    }

    private void switchToPrivateChat(String target) {
        if (target.equalsIgnoreCase(currentUsername) || target.equals(privateChatTarget)) return;
        saveDraft();
        privateChatTarget = target;
        switchConversation(target, true);
        transcript.replace(directMessages.getOrDefault(target, Collections.emptyList()));
    }

    private void saveDraft() {
        if (txtChatInput.getText().isEmpty()) drafts.remove(currentKey());
        else drafts.put(currentKey(), txtChatInput.getText());
    }

    private void switchConversation(String name, boolean direct) {
        clearReplyState();
        txtChatInput.setText(drafts.getOrDefault(currentKey(), ""));
        transcript.clear();
        conversations.select(name, direct);
        updatePin();
        refreshMembersUI();
        txtChatInput.requestFocusInWindow();
    }

    private void setReplyTarget(String sender, String snippet) {
        replyTargetSender = sender;
        replyTargetSnippet = UIUtils.shortPreview(snippet, 90).replace("\n", " ").replace("|", "/");
        String preview = "Đang trả lời " + sender + " · " + replyTargetSnippet;
        lblReplyPreview.setText(preview);
        lblReplyPreview.setFont(UIUtils.fontForText(preview, Font.PLAIN, 13));
        replyPreviewBar.setVisible(true);
        txtChatInput.requestFocusInWindow();
    }

    private void clearReplyState() {
        this.replyTargetSender = null;
        this.replyTargetSnippet = null;
        if (replyPreviewBar != null) {
            replyPreviewBar.setVisible(false);
        }
    }

    private boolean isOnline(String username) {
        return onlineUsers.stream().anyMatch(user -> username.equals(user.getUsername()));
    }

    private boolean canSend() {
        if (isMuted) {
            JOptionPane.showMessageDialog(this, "Bạn đang bị cấm chat bởi Admin!", "Thông báo", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        if (socketClient == null || !socketClient.isConnected()) {
            JOptionPane.showMessageDialog(this, "Đã mất kết nối với máy chủ.");
            return false;
        }
        if (privateChatTarget != null && !isOnline(privateChatTarget)) {
            JOptionPane.showMessageDialog(this, privateChatTarget + " đang ngoại tuyến. Hãy gửi lại khi người này online.");
            return false;
        }
        return true;
    }

    private boolean sendFormattedContent(String rawContent) {
        if (rawContent == null || rawContent.isBlank() || !canSend()) return false;

        String payloadContent = rawContent.trim();
        if (replyTargetSender != null) {
            String safeSnip = replyTargetSnippet != null ? replyTargetSnippet.replace("]]", ")") : "";
            payloadContent = "[[REPLY|" + replyTargetSender + "|" + safeSnip + "]]" + payloadContent;
            clearReplyState();
        }

        if (privateChatTarget != null) {
            socketClient.sendPrivateMessage(privateChatTarget, payloadContent);
        } else {
            socketClient.sendGroupMessage(activeRoom, payloadContent);
        }
        return true;
    }

    private void performSendMessage() {
        String text = txtChatInput.getText().trim();
        if (text.isEmpty()) return;

        if (sendFormattedContent(text)) txtChatInput.setText("");
        txtChatInput.requestFocusInWindow();
    }

    private void createGroup() { new CreateGroupDialog(this, socketClient).setVisible(true); }
    private void joinGroup() { new JoinGroupDialog(this, socketClient, "").setVisible(true); }
    private void changePassword() { new ChangePasswordDialog(this, socketClient).setVisible(true); }

    private void showAddGroupPopup(JButton source) {
        JPopupMenu menu = popup();
        menuItem(menu, "Tạo nhóm mới", "users", this::createGroup);
        menuItem(menu, "Tham gia bằng mã", "join", this::joinGroup);
        menuItem(menu, "Nhắn tin riêng", "compose", () -> showContacts(source));
        menu.show(source, 0, source.getHeight() + 5);
    }

    private void showContacts(JButton source) {
        JPopupMenu menu = popup();
        JPanel contacts = column();
        for (User user : onlineUsers) {
            String name = user.getUsername();
            if (name.equalsIgnoreCase(currentUsername)) continue;
            JButton button = rowButton(name, "compose", () -> {
                menu.setVisible(false);
                switchToPrivateChat(name);
            });
            contacts.add(button);
        }
        if (contacts.getComponentCount() == 0) {
            JLabel empty = label("Chưa có ai khác đang hoạt động", Font.PLAIN, 14, MUTED);
            empty.setBorder(new EmptyBorder(8, 10, 8, 10));
            menu.add(empty);
        } else {
            JScrollPane list = scroll(contacts);
            list.setPreferredSize(new Dimension(235, Math.min(320, contacts.getComponentCount() * 40)));
            menu.add(list);
        }
        menu.show(source, source.getWidth() - menu.getPreferredSize().width, source.getHeight() + 5);
    }

    private void showOptionsMenu(JButton source) {
        JPopupMenu menu = popup();
        menuItem(menu, "Đổi mật khẩu", "key", this::changePassword);
        if (Protocol.ROLE_ADMIN.equalsIgnoreCase(currentRole)) {
            menuItem(menu, "Phát thông báo", "bell", () -> {
                String msg = JOptionPane.showInputDialog(this, "Nội dung thông báo", "Quản trị viên", JOptionPane.PLAIN_MESSAGE);
                if (msg != null && !msg.isBlank()) socketClient.sendAdminCommand(Protocol.ACT_ALERT, "", msg.trim());
            });
            menuItem(menu, "Xóa lịch sử toàn hệ thống", "trash", () -> {
                if (confirm("Xóa vĩnh viễn lịch sử tin nhắn của tất cả các phòng?"))
                    socketClient.sendAdminCommand(Protocol.ACT_CLEAR_HISTORY, "", "");
            });
        }
        menuItem(menu, "Đăng xuất · " + currentUsername, "logout", this::doLogout);
        menu.show(source, 0, source.getHeight() + 5);
    }

    private boolean confirm(String message) {
        return JOptionPane.showConfirmDialog(this, message, "Xác nhận", JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }

    private void changePin() {
        String pin = JOptionPane.showInputDialog(this, "Nhập mã PIN mới cho nhóm " + activeRoom);
        if (pin != null && !pin.isBlank()) socketClient.sendGroupCommand(Protocol.GACT_SET_CODE, activeRoom, pin.trim());
    }

    private void clearGroup() {
        if (confirm("Xóa toàn bộ tin nhắn trong nhóm " + activeRoom + "?")) {
            socketClient.sendGroupCommand(Protocol.GACT_CLEAR_HISTORY, activeRoom, "");
            transcript.clear();
            pinMessage(null);
            conversations.clearPreview(activeRoom);
        }
    }

    private void deleteGroup() {
        if (Protocol.DEFAULT_GROUP.equals(activeRoom)) {
            JOptionPane.showMessageDialog(this, "Không thể giải tán phòng mặc định.");
        } else if (confirm("Giải tán vĩnh viễn nhóm " + activeRoom + "?")) {
            socketClient.sendGroupCommand(Protocol.GACT_DELETE, activeRoom, "");
        }
    }

    private boolean isCurrentGroupLeader() {
        return (activeGroupCreator != null && activeGroupCreator.equals(currentUsername))
                || Protocol.ROLE_ADMIN.equalsIgnoreCase(currentRole);
    }

    private void showUserActionsPopup(User target, boolean muted) {
        String name = target.getUsername();
        JPopupMenu menu = popup();
        menuItem(menu, "Nhắn tin cho " + name, "compose", () -> switchToPrivateChat(name));
        if (privateChatTarget == null && isCurrentGroupLeader()) {
            menuItem(menu, muted ? "Mở chặn trong nhóm" : "Chặn nhắn tin trong nhóm", muted ? "bell" : "bell-off",
                    () -> socketClient.sendGroupCommand(muted ? Protocol.GACT_UNMUTE : Protocol.GACT_MUTE, activeRoom, name));
            if (!Protocol.DEFAULT_GROUP.equals(activeRoom)) {
                menuItem(menu, "Mời ra khỏi nhóm", "logout", () -> {
                    if (confirm("Mời " + name + " ra khỏi nhóm " + activeRoom + "?"))
                        socketClient.sendGroupCommand(Protocol.GACT_KICK, activeRoom, name);
                });
            }
        }
        if (Protocol.ROLE_ADMIN.equalsIgnoreCase(currentRole)) {
            menuItem(menu, "Ngắt kết nối khỏi máy chủ", "logout", () -> socketClient.sendAdminCommand(Protocol.ACT_KICK, name, "Bị Admin đuổi"));
            if (onlineUsers.stream().anyMatch(u -> u.getUsername().equals(name) && u.isMuted())) {
                menuItem(menu, "Mở cấm chat toàn hệ thống", "bell", () -> socketClient.sendAdminCommand(Protocol.ACT_UNMUTE, name, ""));
            } else {
                menuItem(menu, "Cấm chat toàn hệ thống 5 phút", "bell-off", () -> socketClient.sendAdminCommand(Protocol.ACT_MUTE, name, "5"));
                menuItem(menu, "Cấm chat vô thời hạn", "bell-off", () -> socketClient.sendAdminCommand(Protocol.ACT_MUTE, name, "0"));
            }
            menuItem(menu, "Khóa tài khoản", "lock", () -> {
                if (confirm("Khóa tài khoản " + name + "?")) socketClient.sendAdminCommand(Protocol.ACT_BAN, name, "Vi phạm quy tắc");
            });
        }
        for (Component row : members.getComponents()) {
            if (((MemberItemPanel) row).getUser() == target) {
                menu.show(row, 8, row.getHeight());
                break;
            }
        }
    }

    private void sendFileAttachment() {
        if (!canSend() || !btnAttach.isEnabled()) return;
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Chọn ảnh để gửi (tối đa 2 MB)");
        chooser.setAcceptAllFileFilterUsed(false);
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Ảnh JPG, PNG, GIF", "jpg", "jpeg", "png", "gif"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File file = chooser.getSelectedFile();
        final String room = activeRoom;
        final String target = privateChatTarget;
        final String replySender = replyTargetSender;
        final String replySnippet = replyTargetSnippet;
        btnAttach.setEnabled(false);
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() throws Exception {
                if (!file.isFile() || file.length() == 0 || file.length() > common.ImageMessage.MAX_BYTES)
                    throw new java.io.IOException("Vui lòng chọn ảnh có dung lượng từ 1 byte đến 2 MB.");
                byte[] bytes;
                try (java.io.InputStream in = java.nio.file.Files.newInputStream(file.toPath())) {
                    bytes = in.readNBytes(common.ImageMessage.MAX_BYTES + 1);
                }
                String payload = common.ImageMessage.encode(bytes);
                if (replySender != null) {
                    payload = "[[REPLY|" + replySender + "|" +
                            (replySnippet == null ? "" : replySnippet.replace("]]", ")")) + "]]" + payload;
                }
                if (!socketClient.isConnected()) throw new java.io.IOException("Đã mất kết nối với máy chủ.");
                if (target != null) socketClient.sendPrivateMessage(target, payload);
                else socketClient.sendGroupMessage(room, payload);
                return null;
            }
            @Override protected void done() {
                btnAttach.setEnabled(true);
                try {
                    get();
                    if (java.util.Objects.equals(replySender, replyTargetSender)
                            && java.util.Objects.equals(replySnippet, replyTargetSnippet)) clearReplyState();
                } catch (Exception e) {
                    Throwable cause = e.getCause() != null ? e.getCause() : e;
                    JOptionPane.showMessageDialog(ChatRoomFrame.this, cause.getMessage(), "Không gửi được ảnh", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void doLogout() {
        int cf = JOptionPane.showConfirmDialog(this, "Bạn có muốn đăng xuất khỏi hệ thống?", "Đăng xuất", JOptionPane.YES_NO_OPTION);
        if (cf == JOptionPane.YES_OPTION) {
            if (socketClient != null) {
                socketClient.logout();
            }
            dispose();
            SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
        }
    }

    // =========================================================================
    // CALLBACKS NHẬN TÍN HIỆU TỪ SERVERLISTENER (THREAD MẠNG)
    // =========================================================================

    @Override
    public void onPublicMessageReceived(String sender, String role, String timestamp, String content) {
        if ("[JOIN_NOTIFY]".equals(content)) return;
        onGroupMessageReceived(Protocol.DEFAULT_GROUP, sender, role, timestamp, content);
    }

    @Override
    public void onGroupMessageReceived(String groupName, String sender, String role, String timestamp, String content) {
        if ("[JOIN_NOTIFY]".equals(content) || !unlockedGroups.contains(groupName)) return;
        MessagePacket message = new MessagePacket(0, MessagePacket.TYPE_PUBLIC, sender, role, "ALL", groupName, content, timestamp);
        conversations.preview(groupName, message, true, !quietChats.contains(key(groupName, false)));
        if (privateChatTarget == null && activeRoom.equals(groupName)) {
            transcript.append(message);
        }
    }

    @Override
    public void onPrivateMessageReceived(String sender, String target, String timestamp, String content) {
        String other = sender.equals(currentUsername) ? target : sender;
        MessagePacket message = new MessagePacket(0, MessagePacket.TYPE_PRIVATE, sender, Protocol.ROLE_USER, target, content, timestamp);
        List<MessagePacket> thread = directMessages.computeIfAbsent(other, unused -> new ArrayList<>());
        thread.add(message);
        if (thread.size() > 100) thread.remove(0);
        conversations.preview(other, message, true, !quietChats.contains(key(other, true)));
        if (other.equals(privateChatTarget)) transcript.append(message);
    }

    @Override
    public void onSystemMessage(String content) {
        transcript.append(new MessagePacket(0, MessagePacket.TYPE_SYSTEM, "System", "SYSTEM", "ALL", content, ""));
    }

    @Override
    public void onCreateGroupResult(boolean success, String groupName, String groupCode, String message) {
        if (success) {
            unlockedGroups.add(groupName);
            JOptionPane.showMessageDialog(this, "Tạo nhóm thành công!\nTên nhóm: " + groupName + "\nMã nhóm (PIN): " + groupCode + "\n(Hãy chia sẻ mã này cho bạn bè để cùng vào nhóm)", "Tạo Nhóm Thành Công", JOptionPane.INFORMATION_MESSAGE);
            onSelectGroup(groupName);
        } else {
            JOptionPane.showMessageDialog(this, message, "Lỗi Tạo Nhóm", JOptionPane.ERROR_MESSAGE);
        }
    }

    @Override
    public void onJoinGroupResult(boolean success, String groupName, String message) {
        if (success) {
            unlockedGroups.add(groupName);
            onSelectGroup(groupName);
            JOptionPane.showMessageDialog(this, "Đã mở khóa và tham gia nhóm [" + groupName + "] thành công!", "Thành Công", JOptionPane.INFORMATION_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(this, message, "Không Thể Vào Nhóm", JOptionPane.ERROR_MESSAGE);
        }
    }

    @Override
    public void onMyGroupsReceived(List<String> joinedGroups) {
        if (joinedGroups != null) {
            unlockedGroups.addAll(joinedGroups);
        }
    }

    @Override
    public void onGroupListUpdated(List<ChatGroup> groups) {
        unlockedGroups.clear();
        unlockedGroups.add(Protocol.DEFAULT_GROUP);
        for (ChatGroup group : groups) unlockedGroups.add(group.getGroupName());
        conversations.updateGroups(groups);
        if (privateChatTarget == null && !unlockedGroups.contains(activeRoom)) onSelectGroup(Protocol.DEFAULT_GROUP);
        conversations.select(privateChatTarget == null ? activeRoom : privateChatTarget, privateChatTarget != null);
    }

    @Override
    public void onGroupMembersUpdated(String groupName, String creator, List<String[]> members) {
        if (privateChatTarget == null && groupName.equals(activeRoom)) {
            activeGroupCreator = creator != null ? creator : "";
            groupMembers = new ArrayList<>(members);
            refreshMembersUI();
        }
    }

    @Override
    public void onGroupKicked(String groupName, String reason) {
        unlockedGroups.remove(groupName);
        String key = key(groupName, false);
        quietChats.remove(key);
        pins.remove(key);
        drafts.remove(key);
        if (privateChatTarget == null && groupName.equals(activeRoom)) {
            txtChatInput.setText("");
            onSelectGroup(Protocol.DEFAULT_GROUP);
        }
    }

    @Override
    public void onUserListUpdated(List<User> onlineUsers) {
        this.onlineUsers = new ArrayList<>(onlineUsers);
        conversations.updatePeople(onlineUsers);
        for (User user : onlineUsers) {
            if (user.getUsername().equals(currentUsername)) isMuted = user.isMuted();
        }
        refreshMembersUI();
        if (socketClient != null && privateChatTarget == null) socketClient.requestGroupMembers(activeRoom);
    }

    @Override
    public void onHistoryReceived(String groupName, List<MessagePacket> history) {
        if (privateChatTarget != null || !groupName.equals(activeRoom)) return;
        transcript.replace(history);
        if (!history.isEmpty()) {
            MessagePacket last = history.get(history.size() - 1);
            conversations.preview(groupName, last, false, false);
        }
    }

    @Override
    public void onKicked(String reason) {
        JOptionPane.showMessageDialog(this, "Bạn đã bị đuổi khỏi phòng!\nLý do: " + reason, "Bị trục xuất", JOptionPane.WARNING_MESSAGE);
        dispose();
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }

    @Override
    public void onMuted(int minutes, String reason) {
        this.isMuted = true;
        JOptionPane.showMessageDialog(this, "Bạn đã bị cấm chat " + (minutes > 0 ? minutes + " phút" : "vô thời hạn") + ".\nLý do: " + reason, "Cấm Chat", JOptionPane.WARNING_MESSAGE);
    }

    @Override
    public void onUnmuted() {
        this.isMuted = false;
        JOptionPane.showMessageDialog(this, "Bạn đã được quản trị viên mở lại quyền chat!", "Mở Cấm Chat", JOptionPane.INFORMATION_MESSAGE);
    }

    @Override
    public void onChangePasswordResult(boolean success, String message) {
        JOptionPane.showMessageDialog(this, message, success ? "Thành công" : "Lỗi", success ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.ERROR_MESSAGE);
    }

    @Override
    public void onConnectionLost(String reason) {
        JOptionPane.showMessageDialog(this, reason, "Mất kết nối", JOptionPane.ERROR_MESSAGE);
        dispose();
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }

    @Override public void onLoginResult(boolean success, String role, String username, String message) {}
    @Override public void onRegisterResult(boolean success, String message) {}
}
