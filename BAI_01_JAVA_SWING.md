# Bài 1 — Tạo cửa sổ chat đầu tiên bằng Java Swing

Bạn đã biết Java cơ bản. Mục tiêu hôm nay: hiểu cửa sổ, thành phần giao diện, bố cục và sự kiện; tự làm được màn hình nhập text rồi bấm Gửi để thấy text xuất hiện. Socket và cơ sở dữ liệu sẽ được nối vào sau khi bạn hiểu phần giao diện.

Code thực hành: `learning/swing/Bai01Swing.java`. Đây là bài tập độc lập; các tin chỉ xuất hiện trong bộ nhớ của cửa sổ, chưa truyền sang máy khác và chưa lưu vào SQLite.

## 1. Swing có vai trò gì trong đồ án?

Swing là bộ thư viện tạo giao diện desktop trong Java. Với dự án này:

- `LoginFrame` là cửa sổ đăng nhập/đăng ký.
- `ChatRoomFrame` là cửa sổ phòng chat.
- `CreateGroupDialog`, `JoinGroupDialog`, `ChangePasswordDialog` là các hộp thoại thao tác.
- `ServerGUI` là cửa sổ theo dõi server.

Các lớp trên dùng các thành phần chuẩn của Swing và một số thành phần tự viết. Bạn cần nắm thành phần chuẩn trước khi đọc phần vẽ bong bóng và nút tùy chỉnh.

## 2. Bảy thành phần cần nhận diện đầu tiên

| Thành phần | Vai trò | Trong bài thực hành |
| --- | --- | --- |
| `JFrame` | Cửa sổ chính | `Bai01Swing extends JFrame` |
| `JPanel` | Khung chứa để nhóm các thành phần | `root`, `inputPanel` |
| `JLabel` | Hiển thị một nhãn/trạng thái | `lblStatus` |
| `JTextField` | Ô nhập text một dòng | `txtMessage` |
| `JButton` | Nút bấm | `btnSend` |
| `JTextArea` | Vùng text nhiều dòng | `txtHistory` |
| `JScrollPane` | Thêm khả năng cuộn cho thành phần bên trong | Bọc `txtHistory` |

Hãy hình dung cấu trúc chứa của giao diện:

```text
Bai01Swing (JFrame)
└── root (JPanel, BorderLayout)
    ├── NORTH: lblStatus (JLabel)
    ├── CENTER: JScrollPane
    │   └── txtHistory (JTextArea)
    └── SOUTH: inputPanel (JPanel, BorderLayout)
        ├── CENTER: txtMessage (JTextField)
        └── EAST: btnSend (JButton)
```

`new JButton("Gửi")` tạo đối tượng nút. Để nút xuất hiện đúng vị trí, bạn còn cần thêm nó vào container, bố trí container và hiển thị cửa sổ.

## 3. Bố cục: vì sao phải học Layout Manager?

Đoạn này chia khung nhập thành ô text và nút:

```java
JPanel inputPanel = new JPanel(new BorderLayout(8, 0));
inputPanel.add(txtMessage, BorderLayout.CENTER);
inputPanel.add(btnSend, BorderLayout.EAST);
```

`BorderLayout` có các vùng NORTH, SOUTH, EAST, WEST và CENTER. Trong ví dụ, nút nằm bên phải; ô nhập chiếm phần giữa còn lại. Số `8` là khoảng cách ngang giữa các vùng.

Khi cửa sổ rộng ra, layout tính lại cách phân bố kích thước. Bạn nên tập bố trí bằng layout từ đầu thay vì nhớ từng tọa độ `setBounds`.

Trong dự án thật, `ChatRoomFrame` dùng `BorderLayout`, `BoxLayout` và nhiều panel lồng nhau để tổ chức danh sách nhóm, vùng tin nhắn, vùng nhập và danh sách thành viên.

## 4. Sự kiện: bấm nút thì ai gọi hàm?

```java
btnSend.addActionListener(e -> performSendMessage());
txtMessage.addActionListener(e -> performSendMessage());
```

Dòng thứ nhất đăng ký hành động khi bấm nút. Dòng thứ hai đăng ký hành động khi Enter trong ô nhập. Cả hai cùng gọi một phương thức nên cách xử lý nhất quán.

`e -> performSendMessage()` là lambda dùng làm `ActionListener`. Khi đăng ký, bạn cung cấp việc cần thực hiện khi sự kiện xảy ra; phương thức chưa tự chạy chỉ vì bạn vừa gọi `addActionListener`.

Luồng thao tác:

```text
Người dùng bấm Gửi hoặc Enter
 → Swing phát ActionEvent
 → listener gọi performSendMessage()
 → đọc nội dung ô nhập
 → kiểm tra rỗng
 → thêm dòng vào vùng lịch sử
 → xóa ô nhập và cập nhật trạng thái
```

Đây cũng là cách dự án thật gắn nút Send và Enter trong `ChatRoomFrame.setupEvents()`.

## 5. Xử lý nội dung

Mở phương thức `performSendMessage()` trong bài tập và đọc theo từng hành động:

```java
String content = txtMessage.getText().trim();
```

Lấy text từ ô nhập, bỏ khoảng trắng ở đầu và cuối.

```java
if (content.isEmpty()) {
    lblStatus.setText("Hãy nhập nội dung trước khi gửi");
    return;
}
```

Nội dung rỗng thì đổi nhãn trạng thái rồi dừng xử lý. Đây là kiểm tra đầu vào ở UI.

```java
txtHistory.append("Bạn: " + content + "\n");
txtMessage.setText("");
```

Thêm một dòng vào lịch sử rồi làm trống ô nhập. `append` nối thêm, còn `setText` thay toàn bộ nội dung thành phần.

Trong bài này, nút Gửi thêm text trực tiếp. Trong đồ án thật, `performSendMessage()` chuyển nội dung cho `SocketClient`; giao diện hiển thị tin sau khi nhận phản hồi/broadcast từ server. Hãy giữ rõ hai mức thực hành này.

## 6. Vì sao main có invokeLater?

```java
public static void main(String[] args) {
    SwingUtilities.invokeLater(() -> {
        new Bai01Swing().setVisible(true);
    });
}
```

Swing có một luồng xử lý giao diện gọi là Event Dispatch Thread, viết tắt EDT. Các thao tác tạo/cập nhật giao diện trong bài được thực hiện trên luồng đó.

`invokeLater` xếp công việc vào hàng đợi của EDT. Khi EDT xử lý công việc này, constructor tạo giao diện rồi `setVisible(true)` hiển thị cửa sổ. Trong `client/ClientMain.java`, dự án cũng mở `LoginFrame` theo cách này.

Hôm nay chỉ cần nhớ hai quy tắc; buổi về đa luồng sẽ giải thích sâu:

1. Tạo và cập nhật Swing trên EDT.
2. Việc chờ mạng, truy vấn chậm hoặc đọc ảnh lớn cần chạy nền để EDT còn phản hồi thao tác người dùng.

Bài này chỉ xử lý text ngắn trong bộ nhớ nên listener có thể làm trực tiếp. Khi nối Socket, ta sẽ thay cách làm ở phần chờ dữ liệu.

### Lần theo thứ tự chương trình chạy

1. Java gọi main; main đưa công việc tạo cửa sổ vào hàng đợi EDT.
2. Khi EDT thực hiện lambda, new Bai01Swing() tạo một đối tượng cửa sổ. Các field như txtMessage, btnSend, txtHistory được khởi tạo trước phần thân constructor của lớp.
3. Constructor cấu hình các component, thêm chúng vào layout, gắn listener rồi gọi pack để tính kích thước theo nội dung.
4. setVisible(true) hiển thị cửa sổ. Constructor đã hoàn thành; cửa sổ tiếp tục chờ các sự kiện người dùng.
5. Khi người dùng bấm Gửi hoặc Enter, Swing gọi listener đã đăng ký; listener gọi performSendMessage. Hàm này có thể chạy nhiều lần trong vòng đời một cửa sổ.

Phân biệt class và object: JButton là lớp mô tả nút; new JButton("Gửi") tạo một đối tượng nút; btnSend là biến giữ tham chiếu tới đối tượng đó. Tương tự, Bai01Swing là lớp cửa sổ, còn new Bai01Swing() tạo một cửa sổ cụ thể.

Bạn không tự viết vòng while để liên tục hỏi nút đã được bấm chưa. Swing có cơ chế xử lý sự kiện; bạn đăng ký hàm cần gọi khi sự kiện xảy ra.

## 7. Chạy bài thực hành

Mở PowerShell tại thư mục dự án:

```powershell
javac -encoding UTF-8 learning/swing/Bai01Swing.java
java -cp . learning.swing.Bai01Swing
```

Bài này chỉ cần JDK có Swing, không dùng `lib/`, không cần bật server và không tạo dữ liệu chat trong DB.

Hãy thử: nhập “Xin chào” rồi bấm Gửi; nhập “Tin thứ hai” rồi Enter; thử gửi toàn dấu cách; thay đổi kích thước cửa sổ; thêm đủ nhiều dòng để xuất hiện thanh cuộn.

## 8. Bài tập tự sửa

1. Đổi tiêu đề cửa sổ thành tên của bạn. Tìm lời gọi `super(...)`.
2. Thêm nút “Xóa lịch sử”. Khi bấm, vùng lịch sử trống và bộ đếm về 0.
3. Đổi tiền tố “Bạn:” thành tên của bạn.
4. Đưa nút Gửi sang bên trái bằng cách đổi vùng layout.

Với bài 2, bạn cần tạo JButton, thêm vào panel chứa phù hợp và đăng ký listener. Đọc lại sự khác nhau giữa `setText` và `append` trước khi làm.

## 9. Tự kiểm tra

- `JFrame` và `JPanel` khác vai trò thế nào?
- `addActionListener` làm gì? Khi nào `performSendMessage()` thực sự chạy?
- Vì sao bấm nút và Enter đều có thể gọi cùng một phương thức?
- `append` khác `setText` ở đâu?
- Tại sao bài này chưa gửi tin đến cửa sổ khác?

Khi trả lời được và tự thêm nút Xóa lịch sử, bạn đã nắm phần Swing đầu tiên. Bài tiếp theo sẽ làm giao diện đăng nhập nhỏ bằng JLabel, JTextField, JPasswordField, JButton và JOptionPane, rồi chuyển sang cửa sổ chat.
