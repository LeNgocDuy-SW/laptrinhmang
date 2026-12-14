package client.ui;

import client.network.SocketClient;
import javax.swing.*;

/** Đổi mật khẩu tài khoản đang đăng nhập. */
public class ChangePasswordDialog extends ChatFormDialog {
    private final SocketClient client;
    private final JPasswordField txtOldPass;
    private final JPasswordField txtNewPass;
    private final JPasswordField txtConfirmPass;

    public ChangePasswordDialog(JFrame parent, SocketClient client) {
        super(parent, "Đổi mật khẩu", "lock");
        this.client = client;
        txtOldPass = addField("Mật khẩu hiện tại", new JPasswordField());
        txtNewPass = addField("Mật khẩu mới", new JPasswordField());
        txtConfirmPass = addField("Nhập lại mật khẩu mới", new JPasswordField());
        addActions("Xác nhận", this::doChangePassword);
    }

    private void doChangePassword() {
        String oldPass = new String(txtOldPass.getPassword()).trim();
        String newPass = new String(txtNewPass.getPassword()).trim();
        String confirmPass = new String(txtConfirmPass.getPassword()).trim();
        if (oldPass.isEmpty() || newPass.isEmpty()) {
            showError(oldPass.isEmpty() ? txtOldPass : txtNewPass, "Vui lòng nhập đầy đủ mật khẩu.");
            return;
        }
        if (!newPass.equals(confirmPass)) {
            showError(txtConfirmPass, "Mật khẩu xác nhận không khớp.");
            return;
        }
        client.changePassword(oldPass, newPass);
        dispose();
    }
}

