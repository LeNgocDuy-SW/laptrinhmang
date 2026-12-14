package client.ui;

/** Phòng mặc định hiển thị số người đang hoạt động khi chưa có tin nhắn. */
public class RoomCard extends GroupItemPanel {
    private int onlineCount;

    public RoomCard(String title, String dateText, int onlineCount, int unreadCount, Runnable onClick) {
        super(title, dateText, unreadCount, onClick);
        setOnlineCount(onlineCount);
    }

    public void setOnlineCount(int count) {
        onlineCount = count;
        setOnline(count > 0);
    }

    @Override
    protected String defaultPreview() {
        return onlineCount + " người đang hoạt động";
    }

    public void setUnreadCount(int count) { setBadgeCount(count); }
    public int getUnreadCount() { return getBadgeCount(); }
}
