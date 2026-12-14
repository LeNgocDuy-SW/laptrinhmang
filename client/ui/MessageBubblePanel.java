package client.ui;

import common.ImageMessage;
import common.Protocol;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.function.BiConsumer;

/** One row of the conversation. Adjacent rows may share a sender label and avatar. */
public class MessageBubblePanel extends JPanel {
    private static final int AVATAR = 30;
    private static final int MARGIN = 14;
    private static final int ACTION = 28;
    private static final int DEFAULT_WIDTH = 650;
    private final boolean mine;
    private final boolean system;
    private JLabel senderLabel;
    private AvatarPanel avatar;
    private JLabel quote;
    private JTextArea text;
    private Photo photo;
    private int naturalTextWidth;
    private int viewportWidth;
    private boolean follows, precedes;

    public MessageBubblePanel(String sender, String role, String timestamp, String content,
                              boolean isMine, boolean isPrivate, boolean isSystem) {
        this(sender, role, timestamp, content, isMine, isPrivate, isSystem, null);
    }

    public MessageBubblePanel(String sender, String role, String timestamp, String content,
                              boolean isMine, boolean isPrivate, boolean isSystem,
                              BiConsumer<String, String> onReply) {
        super(new BorderLayout(8, 0));
        mine = isMine;
        system = isSystem;
        setOpaque(false);
        String raw = content == null ? "" : content;
        if (system) {
            setBorder(new EmptyBorder(8, MARGIN, 4, MARGIN));
            add(aligned(textBody(raw), FlowLayout.CENTER));
            setViewportWidth(DEFAULT_WIDTH);
            bindChildren(this, null, timestamp);
            return;
        }

        JPanel column = ChatTheme.panel(new BorderLayout());
        if (!mine) {
            avatar = new AvatarPanel(sender, AVATAR);
            JPanel gutter = ChatTheme.panel(new BorderLayout());
            gutter.setPreferredSize(new Dimension(AVATAR, AVATAR));
            gutter.add(avatar, BorderLayout.SOUTH);
            add(gutter, BorderLayout.WEST);
            String name = sender + (Protocol.ROLE_ADMIN.equalsIgnoreCase(role) ? "  ·  Quản trị viên" : "");
            senderLabel = ChatTheme.label(name, Font.PLAIN, 12, ChatTheme.MUTED);
            senderLabel.setBorder(new EmptyBorder(0, 12, 3, 0));
            column.add(senderLabel, BorderLayout.NORTH);
        }
        add(column, BorderLayout.CENTER);

        int alignment = mine ? FlowLayout.RIGHT : FlowLayout.LEFT;
        JPanel stack = ChatTheme.panel(new BorderLayout(0, 3));
        String body = ImageMessage.mainContent(raw);
        if (raw.length() > body.length()) {
            String[] parts = raw.substring(8, raw.indexOf("]]")).split("\\|", 2);
            String preview = parts[0] + "   " + UIUtils.shortPreview(parts.length > 1 ? parts[1] : "", 48);
            quote = ChatTheme.label(preview, Font.PLAIN, 12, ChatTheme.MUTED);
            quote.setBorder(new EmptyBorder(6, 10, 6, 10));
            quote.setIcon(ChatIcon.icon("reply", 14, ChatTheme.MUTED));
            quote.setIconTextGap(6);
            JPanel tray = ChatTheme.rounded(new Color(0x2E3032), 18, new BorderLayout());
            tray.add(quote);
            stack.add(aligned(tray, alignment), BorderLayout.NORTH);
        }

        JComponent view;
        String snippet;
        if (body.startsWith(ImageMessage.PREFIX)) {
            snippet = "[Ảnh]";
            try {
                photo = new Photo(ImageMessage.decode(body));
                view = photo;
            } catch (IOException ex) {
                view = ChatTheme.label("[Không thể hiển thị ảnh]", Font.PLAIN, 13, ChatTheme.MUTED);
            }
        } else if (body.startsWith("[[STICKER|") && body.endsWith("]]")) {
            String[] parts = body.substring(10, body.length() - 2).split("\\|", 2);
            String label = parts.length > 1 ? parts[1] : "Sticker";
            snippet = "[Sticker] " + label;
            view = sticker(parts[0], label);
        } else {
            snippet = body;
            view = textBody(body);
        }

        JPanel line = ChatTheme.panel(new BorderLayout(4, 0));
        line.add(view, BorderLayout.CENTER);
        JButton reply = null;
        if (onReply != null) {
            reply = ChatTheme.iconButton("reply", "Trả lời", 17, ChatTheme.MUTED,
                    () -> onReply.accept(sender, snippet));
            reply.setPreferredSize(new Dimension(ACTION, ACTION));
            JPanel anchor = ChatTheme.panel(new GridBagLayout());
            anchor.add(reply);
            line.add(anchor, mine ? BorderLayout.WEST : BorderLayout.EAST);
        }
        stack.add(aligned(line, alignment), BorderLayout.CENTER);
        column.add(stack, BorderLayout.CENTER);
        setGrouped(false, false);
        setViewportWidth(DEFAULT_WIDTH);
        String info = timestamp == null ? "" : timestamp;
        if (isPrivate) info = "Tin nhắn riêng  ·  " + info;
        bindChildren(this, reply == null ? null : replyHover(reply), info);
    }

    private static JPanel aligned(Component child, int alignment) {
        JPanel wrapper = ChatTheme.panel(new FlowLayout(alignment, 0, 0));
        wrapper.add(child);
        return wrapper;
    }

    // Keep the button's space reserved while its icon is hidden so nothing jumps on hover.
    private MouseAdapter replyHover(JButton button) {
        Icon icon = button.getIcon();
        button.setIcon(null);
        MouseAdapter hover = new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { button.setIcon(icon); }
            @Override public void mouseExited(MouseEvent e) {
                Point p = SwingUtilities.convertPoint(e.getComponent(), e.getPoint(), MessageBubblePanel.this);
                if (!contains(p) && !button.hasFocus()) button.setIcon(null);
            }
        };
        button.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { button.setIcon(icon); }
            @Override public void focusLost(FocusEvent e) { button.setIcon(null); }
        });
        return hover;
    }

    private void bindChildren(JComponent component, MouseAdapter hover, String info) {
        if (component != this && component.getComponentPopupMenu() == null) component.setInheritsPopupMenu(true);
        if (hover != null) component.addMouseListener(hover);
        if (!(component instanceof AbstractButton) && component.getComponentCount() == 0
                && info != null && !info.isEmpty()) {
            String tooltip = component.getToolTipText();
            component.setToolTipText(tooltip == null ? info : tooltip + "  ·  " + info);
        }
        for (Component child : component.getComponents()) {
            if (child instanceof JComponent) bindChildren((JComponent) child, hover, info);
        }
    }

    void setGrouped(boolean followsSameSender, boolean precedesSameSender) {
        if (system || (getBorder() != null && follows == followsSameSender && precedes == precedesSameSender)) return;
        follows = followsSameSender;
        precedes = precedesSameSender;
        if (senderLabel != null) senderLabel.setVisible(!follows);
        if (avatar != null) avatar.setVisible(!precedes);
        setBorder(new EmptyBorder(follows ? 1 : 7, MARGIN, 1, MARGIN));
        repaint();
    }

    void setViewportWidth(int width) {
        if (width <= 0 || width == viewportWidth) return;
        viewportWidth = width;
        int available = width - 2 * MARGIN - AVATAR - 8 - ACTION - 4;
        int limit = system ? Math.max(80, width - 4 * MARGIN)
                : Math.max(80, Math.min(540, Math.min(available, width * 73 / 100)));
        if (text != null) {
            // The wrapped view needs its final width including insets before measuring height.
            int w = Math.min(limit, naturalTextWidth);
            text.setPreferredSize(null);
            text.setSize(w, Short.MAX_VALUE);
            text.setPreferredSize(new Dimension(w, text.getPreferredSize().height));
        }
        if (quote != null) {
            quote.setPreferredSize(null);
            Dimension size = quote.getPreferredSize();
            quote.setPreferredSize(new Dimension(Math.min(limit, size.width), size.height));
        }
        if (photo != null) photo.fit(limit);
        revalidate();
    }

    @Override public Dimension getPreferredSize() {
        Dimension size = super.getPreferredSize();
        // Long sender names should elide instead of pushing the whole chat past the scrollbar.
        if (viewportWidth > 0) size.width = Math.min(viewportWidth, size.width);
        return size;
    }

    @Override public Dimension getMinimumSize() {
        return new Dimension(0, getPreferredSize().height);
    }

    @Override public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }

    private JTextArea textBody(String value) {
        text = new JTextArea(value) {
            @Override protected void paintComponent(Graphics graphics) {
                if (!system) paintBubble(graphics, getWidth(), getHeight());
                super.paintComponent(graphics);
            }
        };
        text.setEditable(false);
        text.setOpaque(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setFont(UIUtils.fontForText(value, Font.PLAIN, system ? 12 : 15));
        text.setForeground(system ? ChatTheme.MUTED : mine ? Color.WHITE : ChatTheme.TEXT);
        text.setSelectionColor(new Color(0x14519E));
        text.setSelectedTextColor(Color.WHITE);
        text.setBorder(system ? new EmptyBorder(0, 0, 0, 0) : new EmptyBorder(7, 13, 7, 13));
        Insets pad = text.getInsets();
        FontMetrics metrics = text.getFontMetrics(text.getFont());
        naturalTextWidth = Math.max(36, metrics.stringWidth(value) + pad.left + pad.right + 2);
        return text;
    }

    private void paintBubble(Graphics graphics, int w, int h) {
        Graphics2D g = (Graphics2D) graphics.create();
        UIUtils.enableAntialiasing(g);
        // Only flatten the touching corners on the sender's edge.
        if (mine) {
            g.translate(w, 0);
            g.scale(-1, 1);
            g.setPaint(new GradientPaint(0, 0, new Color(0x1765F9), w, 0, new Color(0x4941ED)));
        } else g.setColor(new Color(0x343536));
        int r = Math.min(18, Math.min(h, w) / 2);
        int top = follows ? 5 : r, bottom = precedes ? 5 : r;
        Path2D shape = new Path2D.Double();
        shape.moveTo(top, 0);
        shape.lineTo(w - r, 0);
        shape.quadTo(w, 0, w, r);
        shape.lineTo(w, h - r);
        shape.quadTo(w, h, w - r, h);
        shape.lineTo(bottom, h);
        shape.quadTo(0, h, 0, h - bottom);
        shape.lineTo(0, top);
        shape.quadTo(0, 0, top, 0);
        g.fill(shape);
        g.dispose();
    }

    private static JComponent sticker(String icon, String label) {
        boolean image = icon.contains("stickers/") || icon.startsWith("https://") || icon.startsWith("http://")
                || icon.endsWith(".gif") || icon.endsWith(".jpg") || icon.endsWith(".png") || icon.endsWith(".webp");
        if (image) {
            ImageIcon animation = StickerImages.thumbnail(StickerImages.load(icon), 150);
            if (animation == null) return ChatTheme.label("[Sticker] " + label, Font.PLAIN, 13, ChatTheme.MUTED);
            JLabel gif = new JLabel(animation);
            gif.setToolTipText(label);
            return gif;
        }
        JPanel box = ChatTheme.panel(new BorderLayout());
        JLabel emoji = ChatTheme.label(icon, Font.PLAIN, 48, ChatTheme.LIGHT_BLUE);
        emoji.setFont(UIUtils.emojiFont(Font.PLAIN, 48));
        emoji.setHorizontalAlignment(JLabel.CENTER);
        box.add(emoji);
        JLabel caption = ChatTheme.label(label, Font.PLAIN, 12, ChatTheme.MUTED);
        caption.setHorizontalAlignment(JLabel.CENTER);
        box.add(caption, BorderLayout.SOUTH);
        return box;
    }

    /** Keep a bounded thumbnail even for high-resolution phone photos. */
    private static class Photo extends JComponent {
        private final BufferedImage preview;

        Photo(BufferedImage source) {
            double scale = Math.min(1, Math.min(540.0 / source.getWidth(), 350.0 / source.getHeight()));
            int w = Math.max(1, (int) Math.round(source.getWidth() * scale));
            int h = Math.max(1, (int) Math.round(source.getHeight() * scale));
            preview = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = preview.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.drawImage(source, 0, 0, w, h, null);
            g.dispose();
            setToolTipText("Ảnh");
        }

        void fit(int limit) {
            int w = Math.min(limit, preview.getWidth());
            setPreferredSize(new Dimension(w, Math.max(1, w * preview.getHeight() / preview.getWidth())));
        }

        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.clip(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 28, 28));
            g.drawImage(preview, 0, 0, getWidth(), getHeight(), null);
            g.dispose();
        }
    }
}
