# Đối chiếu yêu cầu đồ án Chat Room bằng Java Swing

Ngày kiểm tra: 07/12/2026. Kết luận: dự án đáp ứng các yêu cầu chức năng đã nêu theo hướng **Java Swing + TCP Socket đa luồng + SQLite**. Có các chức năng mở rộng đăng nhập, phân quyền và lưu/nạp lịch sử nhóm. Phần bảo vệ dữ liệu nhóm còn cần hoàn thiện; không nên mô tả là phân quyền đã kín trên mọi đường đọc/nhận dữ liệu.

## 1. Đối chiếu từng yêu cầu

| Yêu cầu | Bằng chứng trong mã nguồn | Đánh giá |
| --- | --- | --- |
| Server trung gian quản lý nhiều client | ChatServer.java:72 mở ServerSocket; :84 accept kết nối, :85 tạo ClientHandler, :86 giao cho pool; RoomManager giữ các kết nối online | Đáp ứng |
| Dùng đa luồng hoặc async socket | ChatServer.java:73 dùng Executors.newCachedThreadPool(); ClientHandler implements Runnable; ServerListener của Desktop là thread đọc mạng | Đáp ứng bằng đa luồng với blocking TCP Socket |
| Đăng nhập | LoginFrame.performSubmit → SocketClient.login → ClientHandler.handleLogin → UserDAO.login | Có |
| Phân quyền | ClientHandler.java:359 kiểm ADMIN; :413 kiểm trưởng nhóm hoặc ADMIN; đăng ký mới gán USER | Có triển khai, còn giới hạn ở quyền đọc/nhận tin nhóm |
| Lưu lịch sử | MessageDAO.saveMessage/getGroupMessages; SQLite messages; ClientHandler.sendChatHistory lấy 30 tin PUBLIC gần nhất theo nhóm | Có, bao gồm giữ tin nhóm sau restart |
| Giao diện Java Swing | LoginFrame và ChatRoomFrame extends JFrame; các hộp thoại extends JDialog; ServerGUI cũng extends JFrame | Đáp ứng, có thể demo bằng 1 server + 2 Desktop |

Đề bài dùng từ “hoặc”, nên không cần làm thêm asynchronous socket nếu đã chọn và triển khai đa luồng. Khi trình bày, gọi đúng công nghệ là TCP blocking Socket kết hợp thread pool, với luồng nhận dữ liệu riêng ở Desktop.

Swing đảm nhiệm cửa sổ, component, layout và sự kiện. Socket đảm nhiệm truyền dữ liệu. Thread đảm nhiệm công việc chờ/chạy đồng thời. JDBC/SQLite đảm nhiệm lưu trữ. Đây là các phần phối hợp trong cùng đồ án.

## 2. Kiểm tra đã thực hiện

Đã biên dịch 38 file Java, gồm mã dự án, kiểm thử và bài Swing thực hành, bằng javac 25.0.2. Output class đặt trong thư mục tạm. Có thông báo API deprecated, không có lỗi biên dịch.

Đã chạy hai bộ kiểm thử hiện có với class mới biên dịch:

| Bộ kiểm thử | Kết quả | Những hành vi liên quan đã được xác minh |
| --- | --- | --- |
| test.SystemIntegrationTest | Exit code 0; 36 điểm kiểm tra PASS | Hai client online, đăng ký/login, role mặc định USER, tin nhóm/riêng, tạo/join nhóm, PIN, mute/kick, membership và tin nhóm còn sau restart; có thêm các kiểm tra Web |
| test.ImageMessageIntegrationTest | Exit code 0; 26 điểm kiểm tra PASS | Codec ảnh, tạo component bong bóng Swing, gửi/nhận ảnh TCP, nạp lịch sử, từ chối ảnh sai, dữ liệu tồn tại sau restart; có thêm các kiểm tra Web/SSE |

SystemIntegrationTest chạy từ thư mục tạm để thao tác tạo/xóa chat_test.db chỉ xảy ra tại đó. Test ảnh tự tạo DB tạm và dùng cổng động. Đã đối chiếu SHA-256 trước/sau: chat.db và chat_test.db trong thư mục dự án không thay đổi.

Các test chạy ở chế độ headless; chưa thao tác thủ công toàn bộ cửa sổ Swing. Kết quả này không phải kiểm thử tải và không xác nhận số lượng client tối đa. JDK 25 phát cảnh báo native access từ thư viện SQLite JDBC; cảnh báo đó không làm hai tiến trình test thất bại.

## 3. Những giới hạn phải nói rõ

1. RoomManager.broadcastToGroup hiện gửi đến mọi kết nối TCP; UI chọn phòng để hiển thị. Cần lọc người nhận theo tư cách thành viên tại server để bảo vệ dữ liệu nhóm.
2. GET_HISTORY phía TCP hiện kiểm đăng nhập nhưng chưa kiểm membership. Cần bổ sung kiểm quyền đọc lịch sử nhóm.
3. Tin riêng được lưu, nhưng getGroupMessages chỉ đọc PUBLIC; chưa có luồng nạp lại toàn bộ hội thoại riêng tương ứng trên UI.
4. Cơ chế mật khẩu hiện dùng SHA-256 với salt cố định và có nhánh tương thích dữ liệu cũ. Đây là phần có thể cải tiến sau khi hiểu xác thực.

Các test hiện có đều qua không đồng nghĩa đã kiểm tra mọi đường vượt quyền. Vì thế kết luận phù hợp là có đủ các thành phần và chức năng cho phạm vi đề bài, kèm các giới hạn cụ thể nêu trên.

## 4. Trình tự học và demo

Học theo LO_TRINH_HOC_DU_AN_CHAT.md; bắt đầu bằng BAI_01_JAVA_SWING.md và learning/swing/Bai01Swing.java. Đọc BAI_01_KIEN_TRUC_VA_TIN_NHAN.md sau khi đã hiểu component và sự kiện Swing.

Demo theo yêu cầu thầy: mở server, mở hai Desktop Swing bằng hai tài khoản; gửi text hai chiều, tạo/tham gia nhóm, thử quyền quản trị, khởi động lại để xem lịch sử. Có thể dùng ServerGUI khi demo. Web là phương án dự phòng và không phải giao diện chính của phần học này.
