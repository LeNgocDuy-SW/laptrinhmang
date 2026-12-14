package client.ui;

import client.network.SocketClient;
import javax.swing.*;

/** Tham gia một nhóm đã chọn hoặc tìm nhóm theo mã. */
public class JoinGroupDialog extends ChatFormDialog {
    private final SocketClient socketClient;
    private final String groupName;
    private final JTextField txtGroupCode;

    public JoinGroupDialog(JFrame parent, SocketClient socketClient, String groupName) {
        super(parent, "Tham gia nhóm", "join");
        this.socketClient = socketClient;
        this.groupName = groupName != null ? groupName : "";
        String label = this.groupName.trim().isEmpty() ? "Mã nhóm (PIN)"
                : "Mã vào nhóm “" + UIUtils.shortPreview(this.groupName, 24) + "”";
        txtGroupCode = addField(label, ChatTheme.input("Nhập mã do trưởng nhóm cung cấp"));
        addActions("Vào nhóm", this::doJoinGroup);
    }

    private void doJoinGroup() {
        String code = txtGroupCode.getText().trim();
        if (code.isEmpty()) {
            showError(txtGroupCode, "Vui lòng nhập mã nhóm.");
            return;
        }
        socketClient.joinGroup(groupName, code);
        dispose();
    }
}

