# Bài đọc luồng — Hai ứng dụng Swing trao đổi tin nhắn

Đây là bài tham khảo sau khi bạn đã học Swing cơ bản. Hãy bắt đầu bằng [Bài 1 — Java Swing](BAI_01_JAVA_SWING.md), rồi quay lại đây để nối thao tác trên giao diện với luồng truyền tin trong dự án.

Điều kiện: bạn đã biết class, object, phương thức, vòng lặp Java và cách gắn sự kiện cho nút bấm Swing. Bài này chưa yêu cầu bạn hiểu toàn bộ đa luồng. Mục tiêu là lần theo một tin nhắn giữa hai ứng dụng Desktop Swing qua server.

## 1. Tình huống cụ thể

Lan và Minh mỗi người mở một ứng dụng Desktop Java Swing, đăng nhập bằng hai tài khoản khác nhau. Lan viết “Chào Minh” trong phòng `Friends & Family` rồi nhấn Send.

Ứng dụng của Lan gửi dữ liệu đến server qua kết nối TCP. Server kiểm tra, lưu rồi phát dữ liệu về các ứng dụng đang kết nối. Ứng dụng Swing của Minh nhận bản tin và thêm bong bóng chat. Hai ứng dụng không cần biết địa chỉ IP của nhau; mỗi ứng dụng cần kết nối được đến server.

```mermaid
sequenceDiagram
    participant L as Swing của Lan
    participant S as Server Java
    participant DB as SQLite
    participant M as Swing của Minh
    L->>S: MSG_GROUP|Friends & Family|Chào Minh
    S->>S: Kiểm đăng nhập, quyền gửi và dữ liệu
    S->>DB: Lưu tin nhắn
    S->>L: NEW_MSG qua TCP
    S->>M: NEW_MSG qua TCP
    L->>L: Thêm bong bóng tin nhắn
    M->>M: Thêm bong bóng tin nhắn
```

Sơ đồ thể hiện luồng bình thường khi gửi hợp lệ. Trong code hiện tại, lưu và phát là hai thao tác riêng, chưa có cơ chế xác nhận từng người nhận đã đọc/nhận bền vững.

## 2. Sáu khái niệm đầu tiên

| Từ | Hiểu trong dự án này |
| --- | --- |
| Client | Ứng dụng Desktop Java Swing của Lan hoặc Minh |
| Server | Chương trình Java nhận yêu cầu, kiểm tra và điều phối |
| IP/host | Địa chỉ hoặc tên máy chạy server |
| Port | Số xác định dịch vụ đích trên máy; server TCP mặc định lắng nghe cổng 5000 |
| Socket | Đầu kết nối mà chương trình dùng để đọc/ghi dữ liệu mạng |
| Protocol | Quy ước để hai phía hiểu chuỗi dữ liệu đang yêu cầu điều gì |

`localhost` nghĩa là máy đang chạy ứng dụng truy cập. Nếu chạy server và cả hai ứng dụng Swing trên cùng một máy, bạn có thể cấu hình host là `127.0.0.1`/`localhost`. Nếu Minh dùng máy khác, host phải là địa chỉ máy chạy server trong mạng mà Minh truy cập được.

Port 5000 không phải mã tài khoản hay số phòng chat. Nhiều client có thể kết nối đến cùng cổng lắng nghe của server; mỗi client có kết nối riêng. Không cần mỗi người một cổng server mới.

## 3. ServerSocket và Socket khác nhau thế nào?

Trong `server/ChatServer.java`, `startServer()` có các ý chính:

```java
serverSocket = new ServerSocket(port);
// ... trong vòng lặp nhận kết nối:
Socket clientSocket = serverSocket.accept();
ClientHandler handler = new ClientHandler(clientSocket, roomManager, userDAO, messageDAO);
threadPool.execute(handler);
```

- `new ServerSocket(port)` mở điểm lắng nghe của server.
- `accept()` chờ một client mới kết nối, rồi trả về `Socket` dành cho kết nối đó.
- `ClientHandler` giữ socket này và xử lý các lệnh từ client tương ứng.
- Thread pool chạy handler để server tiếp tục nhận và xử lý các client khác. Cách hoạt động của luồng sẽ học kỹ ở phần đa luồng sau bài Socket cơ bản.

Phía Desktop, `SocketClient.connect()` mở kết nối đến host/port đã cấu hình. Kết nối tồn tại trong khi người dùng trao đổi nhiều bản tin; không phải gửi một tin là tạo lại kết nối.

## 4. Vì sao server hiểu “Chào Minh” là tin nhóm?

Desktop không chỉ gửi ba chữ “Chào Minh”. Hàm `SocketClient.sendGroupMessage()` đóng gói thêm tên lệnh và tên nhóm:

```java
sendPacket(Protocol.CMD_MSG_GROUP + Protocol.DELIMITER + groupName + Protocol.DELIMITER + content);
```

Với ví dụ này, chuỗi thu được là:

```text
MSG_GROUP|Friends & Family|Chào Minh
```

| Phần | Giá trị | Nghĩa |
| --- | --- | --- |
| Header/lệnh | `MSG_GROUP` | Yêu cầu gửi tin vào nhóm |
| Trường thứ hai | `Friends & Family` | Nhóm đích |
| Nội dung | `Chào Minh` | Text người dùng viết |

Trong `SocketClient.sendPacket()`, `out.println(packet)` gửi chuỗi kèm kết thúc dòng. Phía server dùng `in.readLine()` để đọc một dòng thành một bản tin của giao thức này.

Điểm quan trọng: TCP truyền một luồng byte. Code dự án tự quy định kết thúc dòng là ranh giới bản tin. Không được giả định một lần gọi gửi luôn tương ứng với đúng một lần đọc ở mức TCP.

Ở `ClientHandler.processPacket()`:

```java
String[] parts = packet.split(Protocol.DELIMITER_REGEX, 2);
String command = parts[0];
String payload = parts.length > 1 ? parts[1] : "";
```

Kết quả:

```text
command = MSG_GROUP
payload = Friends & Family|Chào Minh
```

`switch` thấy `MSG_GROUP` thì gọi `handleGroupMessage(payload)`. Hàm đó tiếp tục tách tên nhóm và nội dung. Giới hạn `2` giữ phần còn lại nguyên vẹn, kể cả khi text chứa thêm dấu `|`.

## 5. Ai biết người gửi là Lan?

Gói Desktop `MSG_GROUP` không tự khai username của người gửi. Khi LOGIN thành công, `ClientHandler` đã lưu `username`, `role`, `authenticated` cho kết nối đó. Khi nhận lệnh gửi tin, handler dùng danh tính đã ghi nhận.

Đây là lý do cần phân biệt hai thời điểm:

1. **Kết nối:** hai chương trình đã mở đường đọc/ghi mạng.
2. **Đăng nhập:** server đã kiểm tra tài khoản và gắn danh tính với phiên kết nối.

Có đường truyền chưa đủ quyền gửi tin. Ví dụ, ứng dụng Swing có thể đã mở socket thành công nhưng người dùng nhập sai mật khẩu; server vẫn từ chối lệnh gửi tin của phiên chưa đăng nhập.

## 6. Tại sao vừa cần RoomManager, vừa cần SQLite?

Sau khi kiểm tra điều kiện, `handleGroupMessage()` thực hiện hai việc chính:

```java
messageDAO.saveMessage(msg);
// ... tạo broadcastPacket:
roomManager.broadcastToGroup(groupName, broadcastPacket);
```

| Thành phần | Trả lời câu hỏi nào? |
| --- | --- |
| `MessageDAO` và SQLite | Làm sao mở lại phòng vẫn thấy lịch sử? |
| `RoomManager` | Gửi ngay cho những kết nối đang hoạt động thế nào? |

Nếu chỉ lưu DB mà không gửi bản tin mới qua socket, hai ứng dụng Swing chưa tự có thông báo tức thời. Nếu chỉ phát mà không lưu, người mở lại lịch sử sẽ thiếu tin cũ.

Một chi tiết sẽ học ở phần phân quyền: tên hàm `broadcastToGroup` không bảo đảm code đã lọc người nhận theo membership. Phiên bản hiện tại gửi đến mọi kết nối Desktop TCP rồi UI chọn phòng để hiển thị. Hãy xem hành vi trong thân hàm, không chỉ đọc tên hàm/comment.

## 7. Tin xuất hiện trên Desktop như thế nào?

Server gửi một chuỗi, chẳng hạn:

```text
NEW_MSG|Friends & Family|user1|USER|09:15 AM|Chào Minh
```

`MSG_GROUP` là yêu cầu client gửi đến server. `NEW_MSG` là thông báo server gửi về client. Chúng có cấu trúc và vai trò khác nhau.

`ServerListener` chạy nền, đọc gói nhận được → `handleNewMsg()` tách dữ liệu → gọi callback `onGroupMessageReceived()` → `ChatRoomFrame` kiểm phòng đang mở → `addMessageBubble()` hiển thị.

Callback là cách lớp mạng thông báo “có tin mới” cho phần giao diện. Bạn có thể hình dung interface `ChatEventListener` là bản thỏa thuận về những sự kiện mà giao diện phải biết xử lý. `ServerListener.dispatch()` dùng `SwingUtilities.invokeLater()` để chuyển việc cập nhật giao diện về luồng EDT của Swing; luồng đọc mạng tiếp tục chờ bản tin tiếp theo. Bạn sẽ thực hành kỹ cơ chế này khi ghép Swing với Socket.

## 8. Mở đúng 5 vị trí này trước

1. `client/network/SocketClient.java`: tìm `sendGroupMessage` và `sendPacket`.
2. `server/ClientHandler.java`: tìm `run`, `processPacket`, `handleGroupMessage`.
3. `server/RoomManager.java`: tìm `broadcastToGroup`.
4. `client/network/ServerListener.java`: tìm `handleNewMsg` và `dispatch`.
5. `client/ui/ChatRoomFrame.java`: tìm `performSendMessage`, `onGroupMessageReceived`, `addMessageBubble`.

Vẽ mũi tên nối chúng. Mỗi hàm chỉ ghi một dòng “nhận gì → làm gì → chuyển cho ai”. Chưa cần hiểu các đoạn tạo màu, font và bố cục.

## 9. Bài tập đọc luồng

Trả lời bằng lời của bạn, không cần chép định nghĩa:

1. Có hai client cùng nối đến server port 5000. Có cần đổi server thành port 5001 cho người thứ hai không? Vì sao?
2. `ServerSocket.accept()` trả về cái gì? Ai dùng kết quả đó?
3. Sau khi kết nối TCP thành công, vì sao client chưa được coi là đã đăng nhập?
4. Với `MSG_GROUP|Nhom A|A|B`, khi tách header bằng `split("\\|", 2)`, command và payload là gì? Sau khi tách payload bằng cùng giới hạn, content là gì?
5. Nếu bỏ `messageDAO.saveMessage()` nhưng vẫn broadcast, người đang online và người mở lại lịch sử có thể thấy khác nhau thế nào?
6. `MSG_GROUP` và `NEW_MSG` đi theo hai chiều nào?
7. Trong ứng dụng Swing của Minh, lớp nào đọc bản tin từ socket? Callback nào đưa tin đến `ChatRoomFrame`, và vì sao việc sửa giao diện phải chuyển về EDT?

Bạn hoàn thành bài này khi tự kể được hành trình của “Chào Minh” trong 1–2 phút và phân biệt được kết nối, đăng nhập, lưu dữ liệu, phát dữ liệu, hiển thị dữ liệu.

Sau khi hoàn thành Swing cơ bản và bài đọc luồng này: tự viết một TCP echo server và echo client rất nhỏ, chạy qua hai terminal; sau đó mở rộng lên nhiều client bằng đa luồng và nối vào giao diện Swing.
