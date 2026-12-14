package client.ui;

import client.network.SocketClient;
import javax.swing.*;

/** Tạo nhóm chat mới có mã bảo vệ. */
public class CreateGroupDialog extends ChatFormDialog {
    private final SocketClient socketClient;
    private final JTextField txtGroupName;
    private final JTextField txtGroupCode;

    public CreateGroupDialog(JFrame parent, SocketClient socketClient) {
        super(parent, "Tạo nhóm mới", "users");
        this.socketClient = socketClient;
        txtGroupName = addField("Tên nhóm", ChatTheme.input("Ví dụ như Nhóm Lập trình mạng"));
        txtGroupCode = addField("Mã nhóm (PIN)", ChatTheme.input("Đặt mã để mời thành viên"));
        addActions("Tạo nhóm", this::doCreateGroup);
    }

    private void doCreateGroup() {
        String name = txtGroupName.getText().trim();
        String code = txtGroupCode.getText().trim();
        if (name.isEmpty()) {
            showError(txtGroupName, "Vui lòng nhập tên nhóm.");
            return;
        }
        if (code.isEmpty()) {
            showError(txtGroupCode, "Vui lòng nhập mã nhóm.");
            return;
        }
        socketClient.createGroup(name, code);
        dispose();
    }
}

