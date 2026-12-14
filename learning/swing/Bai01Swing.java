package learning.swing;

import javax.swing.*;
import java.awt.BorderLayout;

/**
 * Bai tap Swing doc lap: nhap text va hien thi ngay trong cua so.
 * Chua ket noi server va chua luu co so du lieu.
 */
public class Bai01Swing extends JFrame {
    private final JTextArea txtHistory = new JTextArea(12, 36);
    private final JTextField txtMessage = new JTextField();
    private final JButton btnSend = new JButton("Gửi");
    private final JLabel lblStatus = new JLabel("Chưa có tin nhắn");
    private int messageCount = 0;

    public Bai01Swing() {
        super("Bài 1 - Java Swing");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        txtHistory.setEditable(false);
        txtHistory.setLineWrap(true);
        txtHistory.setWrapStyleWord(true);

        JPanel inputPanel = new JPanel(new BorderLayout(8, 0));
        inputPanel.add(txtMessage, BorderLayout.CENTER);
        inputPanel.add(btnSend, BorderLayout.EAST);

        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        root.add(lblStatus, BorderLayout.NORTH);
        root.add(new JScrollPane(txtHistory), BorderLayout.CENTER);
        root.add(inputPanel, BorderLayout.SOUTH);
        setContentPane(root);

        // Nhap Enter va bam Gui cung thuc hien mot hanh dong.
        btnSend.addActionListener(e -> performSendMessage());
        txtMessage.addActionListener(e -> performSendMessage());

        pack();
        setLocationRelativeTo(null);
    }

    private void performSendMessage() {
        String content = txtMessage.getText().trim();
        if (content.isEmpty()) {
            lblStatus.setText("Hãy nhập nội dung trước khi gửi");
            return;
        }

        txtHistory.append("Bạn: " + content + "\n");
        txtMessage.setText("");
        messageCount++;
        lblStatus.setText("Đã thêm " + messageCount + " tin nhắn trong cửa sổ này");
        txtHistory.setCaretPosition(txtHistory.getDocument().getLength());
        txtMessage.requestFocusInWindow();
    }

    public static void main(String[] args) {
        // Tao va hien thi giao dien tren Event Dispatch Thread (EDT).
        SwingUtilities.invokeLater(() -> {
            new Bai01Swing().setVisible(true);
        });
    }
}
