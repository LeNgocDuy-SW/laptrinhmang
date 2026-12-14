package client.ui;

import common.User;
import java.awt.*;

/** Thành viên trong bảng thông tin của cuộc trò chuyện. */
public class MemberItemPanel extends ChatListRow {
    private final User user;
    private final boolean groupLeader;
    private final String title;
    private final AvatarPanel avatar;

    public MemberItemPanel(User user, boolean isCurrentUser, Runnable onActionClick) {
        this(user, isCurrentUser, false, onActionClick);
    }

    public MemberItemPanel(User user, boolean isCurrentUser, boolean groupLeader, Runnable onActionClick) {
        super(54, user.getUsername(), isCurrentUser ? null : onActionClick);
        this.user = user;
        this.groupLeader = groupLeader;
        title = user.getUsername() + (isCurrentUser ? " (Bạn)" : "");
        avatar = new AvatarPanel(user.getUsername(), 38, user.isOnline(), true);
    }

    public User getUser() { return user; }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        int center = getHeight() / 2;
        boolean online = user.isOnline() && !"OFFLINE".equalsIgnoreCase(user.getStatus());
        avatar.setOnline(online);
        Color surface = paintSurface(g2, false);
        avatar.paintAvatar(g2, 8, center - 19, surface);
        drawLine(g2, title, 57, center - 3, getWidth() - 8, ChatTheme.TEXT, Font.BOLD, 14);
        String role = groupLeader ? "Trưởng nhóm" : user.isAdmin() ? "Quản trị viên" : "";
        String status = user.isMuted() ? "Đã tắt quyền chat" : online ? "Đang hoạt động" : "Ngoại tuyến";
        String detail = role.isEmpty() ? status : role + " · " + status;
        drawLine(g2, detail, 57, center + 14, getWidth() - 8,
                user.isMuted() ? ChatTheme.DANGER : ChatTheme.MUTED, Font.PLAIN, 12);
        g2.dispose();
    }
}
