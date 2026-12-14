# Lộ trình đồ án Chat Room bằng Java Swing

Dành cho bạn đã biết Java cơ bản, chưa học Swing chuyên sâu, Socket và đa luồng. Yêu cầu chính của đồ án là ứng dụng Java Swing; Web chỉ là phương án dự phòng. Vì vậy toàn bộ 30 buổi bắt buộc bên dưới tập trung vào Desktop Swing, TCP, đa luồng và SQLite. Phần Web để đọc thêm sau khi hoàn thành Desktop.

Kế hoạch gợi ý: 6 tuần, 5 buổi/tuần, mỗi buổi 60–90 phút. Nhịp học có thể giãn theo mức thực hành. Tài liệu đối chiếu mã nguồn ngày 07/12/2026.

Mục tiêu: tự dựng giao diện đăng nhập/phòng chat bằng Swing, gắn đúng sự kiện, kết nối tới server mà giao diện vẫn phản hồi, lưu/nạp lịch sử, và giải thích được luồng gửi/nhận giữa hai ứng dụng Desktop.

## 1. Bắt đầu từ bài Swing

- Bài học đầu tiên: `BAI_01_JAVA_SWING.md`.
- Code chạy độc lập: `learning/swing/Bai01Swing.java`.
- Bài đọc sau khi biết giao diện cơ bản: `BAI_01_KIEN_TRUC_VA_TIN_NHAN.md`, mô tả hai ứng dụng Swing trao đổi qua TCP.

Bài tập đầu chỉ thêm text vào cửa sổ hiện tại. Từ đó ta lần lượt thêm form đăng nhập, chuyển cửa sổ, mạng, xử lý nền và dữ liệu. Không cần hiểu toàn bộ phần tùy chỉnh giao diện của dự án ngay trong buổi đầu.

## 2. Các phần chính của đồ án Desktop

| Thành phần | Công nghệ | Công việc |
| --- | --- | --- |
| Giao diện người dùng | Java Swing | LoginFrame, ChatRoomFrame, hộp thoại nhóm/đổi mật khẩu |
| Kết nối Desktop | TCP Socket, UTF-8 | Gửi lệnh và nhận bản tin qua kết nối đang mở |
| Server | ServerSocket, ClientHandler, thread pool | Nhận nhiều client và xử lý yêu cầu |
| Điều phối | RoomManager | Danh sách online, gửi tin nhóm/riêng, xử lý quản trị |
| Lưu dữ liệu | SQLite, JDBC, DAO | Tài khoản, tin nhắn, nhóm, thành viên, chặn chat trong nhóm |
| Giao diện quản lý server | Java Swing | Log, bảng người online, nút quản lý server/client |

```mermaid
flowchart LR
    A[Desktop Swing A] <-->|TCP| H1[ClientHandler A]
    B[Desktop Swing B] <-->|TCP| H2[ClientHandler B]
    H1 --> R[RoomManager]
    H2 --> R
    R --> H1
    R --> H2
    H1 --> D[DAO]
    H2 --> D
    D <--> DB[(SQLite)]
```

Code hiện tại còn khởi động WebChatServer cùng ChatServer. Khi thực hành Desktop, bạn dùng hai cửa sổ Swing và cổng TCP; không cần mở trình duyệt. Sơ đồ trên tập trung vào đường đi của Desktop, không hàm ý đã loại Web khỏi mã nguồn.

## 3. Kiến thức Swing cần học theo thứ tự

| Thứ tự | Chủ đề | Mục tiêu | Nơi đối chiếu trong dự án |
| --- | --- | --- | --- |
| 1 | JFrame và vòng đời | Mở cửa sổ, đóng, dispose, setVisible | ClientMain.main, LoginFrame, ChatRoomFrame |
| 2 | Control cơ bản | JLabel, JTextField, JPasswordField, JButton, JTextArea | LoginFrame.initComponents; bài tập Bai01Swing |
| 3 | Container và layout | JPanel, BorderLayout, FlowLayout, GridLayout, BoxLayout, GridBagLayout | LoginFrame và ChatRoomFrame.initComponents |
| 4 | Sự kiện | ActionListener, lambda, Enter, MouseAdapter, WindowAdapter | ChatRoomFrame.setupEvents |
| 5 | Trạng thái UI | getText/setText, setEnabled, validation, thông báo lỗi | LoginFrame.performSubmit, showError |
| 6 | Hộp thoại/menu | JDialog, JOptionPane, JPopupMenu | CreateGroupDialog, JoinGroupDialog, các menu ChatRoomFrame |
| 7 | Nội dung động | JScrollPane, thêm/xóa panel, revalidate, repaint | addMessageBubble, refreshMembersUI |
| 8 | Luồng giao diện EDT | invokeLater, phân biệt việc UI với việc chạy nền | ClientMain; ServerListener.dispatch |
| 9 | Công việc nền | Thread, SwingWorker, doInBackground/done | LoginFrame.performSubmit; ChatRoomFrame.sendFileAttachment |
| 10 | Bảng dữ liệu | JTable, DefaultTableModel, chọn dòng | ServerGUI.createUserTableCard |
| 11 | Tái sử dụng và tự vẽ | Kế thừa component, paintComponent, Graphics2D, preferred size | PillButton, PillTextField, AvatarPanel, MessageBubblePanel |

Các lớp như PillButton và PillTextField là lớp của dự án kế thừa control Swing chuẩn. Chúng vẫn là Swing, được bổ sung cách vẽ/hành vi. Hãy dựng phiên bản bằng JButton/JTextField trước, rồi mới tìm hiểu phần tự vẽ.

Swing là phần giao diện của hệ thống. Để làm chat nhiều máy, bạn học tiếp TCP Socket; để giao diện không đứng khi chờ mạng, bạn học đa luồng; để mở lại vẫn còn lịch sử, bạn học JDBC/SQLite.

## 4. Lộ trình 6 tuần, 30 buổi

| Tuần / buổi | Học gì | Bài thực hành / kết quả |
| --- | --- | --- |
| 1 / 1 | JFrame, JPanel, control; BAI_01_JAVA_SWING.md | Chạy Bai01Swing, giải thích cây thành phần và thêm nút Xóa lịch sử |
| 1 / 2 | JLabel, JTextField, JPasswordField, JButton | Tự dựng form đăng nhập nhỏ bằng control chuẩn |
| 1 / 3 | BorderLayout, FlowLayout, GridLayout | Bố trí phòng chat: tiêu đề, lịch sử, ô nhập, nút Gửi; thử resize |
| 1 / 4 | ActionListener, lambda và Enter | Gắn bấm Gửi/Enter cùng một hàm, chặn nội dung rỗng |
| 1 / 5 | Trạng thái và validation | Hiển thị lỗi bằng JLabel/JOptionPane, đổi trạng thái enabled của nút |
| 2 / 6 | Chuyển màn hình và truyền object | Từ form đăng nhập mẫu mở phòng chat; hiểu setVisible và dispose |
| 2 / 7 | JDialog, modal, JOptionPane | Viết hộp thoại tạo nhóm, trả tên nhóm về cửa sổ cha; đối chiếu CreateGroupDialog |
| 2 / 8 | JScrollPane, BoxLayout, UI động | Dùng JPanel làm danh sách tin, thêm/xóa các panel; hiểu revalidate/repaint |
| 2 / 9 | Callback/interface, dữ liệu giả lập | Tạo một callback có tin mới để UI cập nhật; đọc ChatEventListener |
| 2 / 10 | EDT và công việc nền | Dùng SwingWorker mô phỏng chờ 2 giây bằng Thread.sleep trong doInBackground; done cập nhật nhãn; cửa sổ vẫn thao tác được |
| 3 / 11 | Client–Server, IP/port, Socket/ServerSocket | Đọc bài luồng Desktop; tự vẽ hai client nối cùng một server |
| 3 / 12 | Stream, UTF-8, readLine/println | Viết echo server/client rất nhỏ trong hai terminal |
| 3 / 13 | Protocol, header/payload, split có giới hạn | Tách MSG_GROUP và giữ nguyên dấu phân cách nằm trong content |
| 3 / 14 | Nối giao diện với Socket | Nút Gửi của Swing chuyển text cho lớp mạng riêng; nhận trả lời qua listener nền |
| 3 / 15 | Callback mạng về EDT | Hiển thị echo trên Swing bằng invokeLater; giải thích vì sao không đặt vòng readLine trên EDT |
| 4 / 16 | Thread, Runnable và blocking I/O | Làm server phục vụ hai client; một client im lặng không giữ client kia |
| 4 / 17 | ExecutorService, RoomManager, broadcast | Đọc startServer/run; dựng console chat chuyển text giữa hai kết nối |
| 4 / 18 | ConcurrentHashMap, synchronized, volatile, race | Giải thích trạng thái dùng chung và chuỗi kiểm tra online rồi thêm client |
| 4 / 19 | Luồng thật của Desktop | Trace performSendMessage → SocketClient → ClientHandler → RoomManager → ServerListener → UI |
| 4 / 20 | Đóng socket, logout và lỗi mạng | Dùng WindowAdapter để thoát an toàn, quan sát UI khi mất kết nối |
| 5 / 21 | SQL và 5 bảng SQLite | Vẽ quan hệ tài khoản/nhóm/thành viên/tin/mute nhóm |
| 5 / 22 | JDBC, DAO, PreparedStatement, try-with-resources | Trong bài tập riêng, lưu rồi đọc lại tin bằng JDBC; tránh việc chậm trên EDT |
| 5 / 23 | Login/register, hash và role | Lần theo LoginFrame.performSubmit đến UserDAO.login rồi callback mở ChatRoomFrame |
| 5 / 24 | Lịch sử tin và đổi phòng | Theo requestHistory → MessageDAO → HISTORY → onHistoryReceived; giải thích nạp 30 tin |
| 5 / 25 | Nhóm/PIN/membership/quyền | Tạo/join/kick/mute nhóm bằng hai Desktop, phân biệt trưởng nhóm và ADMIN |
| 6 / 26 | JTable và GUI server | Đọc ServerGUI: log, bảng online, chọn dòng, nút quản trị |
| 6 / 27 | Component tùy chỉnh và vẽ | Đọc PillButton/AvatarPanel/MessageBubblePanel; thử tùy chỉnh một control trong bản bài tập |
| 6 / 28 | Ảnh, JFileChooser, Base64, SwingWorker | Theo dõi chọn ảnh → xử lý nền → gửi → nhận → hiển thị; kiểm dữ liệu ở server |
| 6 / 29 | Kiểm thử Desktop, classpath và JAR | Demo 1 server + 2 Desktop; kiểm login/chat/nhóm/lịch sử/logout, phân biệt source/class/JAR |
| 6 / 30 | Hoàn thiện và trình bày | Tự dựng Swing chat tối giản và trình bày luồng trong 10 phút, chỉ rõ điểm chưa làm |

Web/API/SSE, JavaScript, Docker và chia sẻ qua Internet là nội dung tùy chọn sau 30 buổi. Chúng không nằm trong tiêu chí hoàn thành lộ trình Swing này.

## 5. Cách học một buổi

1. 10 phút: xem yêu cầu, vẽ giao diện hoặc dự đoán luồng.
2. 15–20 phút: đọc 1–3 hàm liên quan, ghi input/output và người gọi.
3. 25–40 phút: tự gõ bài nhỏ, chạy, thay đổi một hành vi.
4. 10 phút: kể lại bằng lời mà không nhìn code.
5. 5–10 phút: thử một trường hợp lỗi hoặc trả lời câu hỏi tự kiểm tra.

Với Swing, luôn phân biệt 4 việc: tạo component; đặt component vào layout; đăng ký sự kiện; thực hiện xử lý khi sự kiện xảy ra. Có một JButton chưa có nghĩa đã có hành vi cho nó.

## 6. Thứ tự đọc code của dự án

| Khi học | File / hàm | Điều cần hiểu |
| --- | --- | --- |
| Swing mở cửa sổ | client/ClientMain.java:10 | invokeLater mở LoginFrame trên EDT |
| Swing form | client/ui/LoginFrame.java:30, :57 | JFrame, field UI, initComponents và các panel |
| Giao diện chat | client/ui/ChatRoomFrame.java:77, :107 | Constructor, layout, dữ liệu và component |
| Sự kiện chat | ChatRoomFrame.java:512, :609 | Send và Enter gọi cùng performSendMessage |
| Đăng nhập | LoginFrame.java:535, :576 | Chờ kết nối chạy nền, callback mở phòng chat |
| Gửi mạng | client/network/SocketClient.java:26, :58, :84 | Kết nối và gửi chuỗi UTF-8 |
| Nhận mạng | client/network/ServerListener.java:38, :204, :292 | Đọc nền, parse gói, chuyển callback về UI |
| Server TCP | server/ChatServer.java:68; server/ClientHandler.java:59, :77 | accept, thread pool, handler và switch lệnh |
| Điều phối | server/RoomManager.java:147, :162 | Broadcast và gửi riêng |
| Lưu dữ liệu | server/db/DatabaseConnection.java, UserDAO.java, MessageDAO.java, GroupDAO.java | Schema và các thao tác SQL |
| Tin động / ảnh | ChatRoomFrame.java:618, :941, :1011 | Thêm bong bóng, SwingWorker và callback nhận tin |
| GUI server | server/ui/ServerGUI.java | JTable, model, log, các nút quản trị |

Ở giai đoạn đầu, chỉ đọc các đoạn dựng control chuẩn và gắn sự kiện. Phần paintComponent, đồ họa và hiệu ứng để đến khi bạn đã tự làm được phiên bản giao diện nhỏ.

## 7. Hai luồng quan trọng phải kể được

### Đăng nhập Desktop

```text
ClientMain → LoginFrame
 → người dùng nhập và bấm Đăng nhập
 → performSubmit(): đọc input, kiểm rỗng, vô hiệu hóa nút
 → thread nền gọi SocketClient.connect() rồi login()
 → TCP: LOGIN|username|password
 → ClientHandler.handleLogin() → UserDAO.login()
 → server trả LOGIN_RES
 → ServerListener đọc, parse và dispatch callback
 → LoginFrame.onLoginResult()
 → mở ChatRoomFrame, truyền cùng SocketClient, đóng cửa sổ login
```

Kết nối thành công chỉ xác nhận đã mở được đường trao đổi mạng. Đăng nhập còn cần server kiểm tra tài khoản và gắn danh tính cho kết nối.

### Gửi và nhận tin Desktop

```text
ActionEvent từ nút Gửi hoặc Enter
 → ChatRoomFrame.performSendMessage()
 → SocketClient.sendGroupMessage()
 → TCP: MSG_GROUP|groupName|content
 → ClientHandler.handleGroupMessage(): kiểm điều kiện gửi
 → MessageDAO.saveMessage(): lưu lịch sử
 → RoomManager.broadcastToGroup(): phát bản tin
 → TCP: NEW_MSG|groupName|sender|role|time|content
 → ServerListener.handleNewMsg()
 → callback onGroupMessageReceived() trên luồng UI
 → ChatRoomFrame.addMessageBubble()
 → cập nhật panel và cuộn xuống tin mới
```

Trong bài Swing đầu, bấm Gửi sẽ thêm text trực tiếp vào JTextArea. Trong đồ án, Desktop đợi bản tin từ server rồi hiển thị. Việc nối mạng là bước thay đổi luồng dữ liệu, không chỉ là đổi giao diện.

`RoomManager` hiện phát tin nhóm đến mọi kết nối Desktop rồi UI chọn phòng để hiển thị. Tên broadcastToGroup không tự bảo đảm đã lọc membership ở tầng nhận. Đây là bài học phân quyền cho phần nâng cao.

## 8. EDT và luồng nền

| Việc | Nên đặt ở đâu? |
| --- | --- |
| Tạo cửa sổ, đổi text/màu, thêm panel, cập nhật bảng | EDT |
| ActionListener xử lý nhanh | EDT |
| Chờ kết nối hoặc đọc socket bằng readLine | Luồng nền |
| Đọc/kiểm ảnh hoặc truy vấn DB có thể chậm | Luồng nền |
| Cập nhật UI sau khi nền xong | invokeLater hoặc SwingWorker.done |

invokeLater xếp việc lên EDT; nó không biến một tác vụ chậm thành tác vụ chạy nền. SwingWorker.doInBackground chạy nền; done chạy trên EDT. javax.swing.Timer gọi listener trên EDT nên listener cũng cần nhanh.

Trong code có một số thao tác như nút start/stop của ServerGUI còn thực hiện công việc trực tiếp từ EDT. Không nên suy ra mọi I/O trong phiên bản hiện tại đã được tách nền đầy đủ; khi tự viết, hãy kiểm tra đường gọi cụ thể.

## 9. Thực hành với hai ứng dụng Swing

Bài đầu không cần server:

```powershell
javac -encoding UTF-8 learning/swing/Bai01Swing.java
java -cp . learning.swing.Bai01Swing
```

Khi đến buổi chạy toàn dự án, biên dịch bằng script hiện có:

```powershell
.\compile.bat
```

Mở terminal server học, dùng DB riêng và cổng riêng:

```powershell
java "-Dchat.db.path=chat_learning.db" "-Dfile.encoding=UTF-8" -cp ".;lib/*" server.ServerMain --cli --port 5500 --web-port 8081
```

CLI giúp đọc log khi học mạng. Đồ án còn có ServerGUI viết bằng Swing để học và demo ở phần sau. Server học hiện vẫn mở cổng Web, nhưng bài thực hành dùng hai Desktop.

Mở hai terminal khác, chạy cùng lệnh sau ở mỗi terminal:

```powershell
java "-Dfile.encoding=UTF-8" -cp ".;lib/*" client.ClientMain
```

Ở cả hai cửa sổ login, mở cấu hình và đặt Host 127.0.0.1, Port 5500. Đăng nhập cửa sổ A bằng user1/123456 và cửa sổ B bằng admin/admin123. Đây là tài khoản seed của DB mới; nếu DB học đã có thay đổi thì dùng mật khẩu hiện có.

Nhập users trong terminal server để xem online, quit để tắt. Chọn cổng trống tương ứng nếu các cổng ví dụ đang được chương trình khác sử dụng. Khi chuyển sang ServerGUI và cổng mặc định, nhớ chỉnh lại port của client cho khớp.

Không cần mở Web hoặc tạo link Internet để hoàn thành các bài Desktop.

## 10. Dữ liệu và các điểm cần hiểu đúng

| Nơi lưu | Dữ liệu | Sau restart với cùng DB |
| --- | --- | --- |
| users | Tài khoản, hash mật khẩu, role, ban status | Còn |
| messages | Tin nhóm/riêng, ảnh biểu diễn trong content | Còn |
| chat_groups | Tên, PIN, trưởng nhóm | Còn |
| group_members | Thành viên từng nhóm | Còn |
| group_mutes | Chặn gửi theo nhóm | Còn |
| RAM RoomManager | Kết nối online và mute toàn hệ thống kèm thời hạn | Không giữ phiên online; global mute mất |

Các điểm thực tế trong code hữu ích khi học sâu:

- Giao thức TCP là chuỗi UTF-8 kết thúc bằng newline; không dùng ObjectOutputStream dù MessagePacket có implements Serializable.
- Desktop nạp 30 tin PUBLIC gần nhất theo nhóm; có lưu PRIVATE chưa đồng nghĩa đã hoàn thiện UI nạp lịch sử riêng.
- GET_HISTORY phía TCP hiện kiểm đăng nhập nhưng chưa kiểm membership. Lọc UI chưa đủ để bảo vệ dữ liệu nhóm.
- Hash hiện dùng SHA-256 với salt cố định; UserDAO còn nhánh tương thích so sánh trực tiếp password với giá trị DB.
- Trưởng nhóm được suy từ creator của nhóm; một USER vẫn có thể là trưởng nhóm.
- GROUP_LIST thực tế dùng thứ tự groupName:memberCount:creator.
- Kiểm PIN trùng ở DAO chưa tương đương ràng buộc UNIQUE trong DB; tạo/xóa nhóm chưa có transaction đầy đủ.
- ConcurrentHashMap không tự làm nguyên tử toàn bộ chuỗi kiểm tra online rồi thêm client.

Đây là nội dung phân tích/cải tiến sau khi bạn hiểu luồng. Lộ trình này không sửa logic ứng dụng gốc.

## 11. Kiểm thử và tiêu chí hoàn thành

Đầu tiên hãy kiểm bằng thao tác thật với hai Desktop: login đúng/sai, gửi/nhận text, Enter, nhóm/PIN, mute/kick, ảnh, đổi nhóm, lịch sử sau restart và đóng cửa sổ.

Bộ test đã có:

- run_tests.bat gọi SystemIntegrationTest, test này xóa/tạo lại chat_test.db và dùng các cổng 5005, 8085, 8081. Không chạy cùng server học trên cổng 8081.
- ImageMessageIntegrationTest dùng DB tạm và tự tạo server; có kiểm cả kênh Web. Bạn có thể đọc trước các ca codec/hiển thị Swing và Desktop; phần liên kênh là tùy chọn học thêm.
- test/web_image_test.js thuộc phần Web dự phòng.

Bạn đạt mục tiêu khi tự dựng được cửa sổ và layout; gắn sự kiện; phân biệt UI với dữ liệu; giải thích EDT/luồng nền; trace login/gửi/nhận qua đúng các hàm; và demo hai Desktop trao đổi mà giao diện vẫn phản hồi.

Đã cập nhật kiểm chứng ngày 07/12/2026: biên dịch 38 file Java gồm mã dự án, test và bài thực hành; SystemIntegrationTest đạt 36 điểm kiểm tra, ImageMessageIntegrationTest đạt 26 điểm kiểm tra. Các test chạy trên DB tách biệt, ở chế độ headless; chưa thao tác thủ công toàn bộ GUI. Xem DOI_CHIEU_YEU_CAU_DO_AN.md để biết phạm vi xác minh và giới hạn.

## 12. Web dự phòng — đọc thêm sau

Nếu cần hiểu phần dự phòng, bắt đầu từ server/web/WebChatServer.java và web/app.js: gửi bằng HTTP JSON, nhận bằng SSE, có polling dự phòng. RoomManager dùng callback để nối với Desktop, SQLite lưu lịch sử. Session Web hiện đơn giản, cần phân biệt với cơ chế xác thực phiên hoàn chỉnh.

Phần này không thuộc bài Swing bắt buộc. Ưu tiên hiện tại là BAI_01_JAVA_SWING.md và tự thêm nút Xóa lịch sử trong learning/swing/Bai01Swing.java.
