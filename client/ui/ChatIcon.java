package client.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.QuadCurve2D;
import javax.swing.Icon;

/** Toolbar icons on a 24-unit grid, independent of the installed symbol fonts. */
final class ChatIcon implements Icon {
    private static final BasicStroke OUTLINE = new BasicStroke(1.85f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    private final String name;
    private final int size;
    private final Color color;

    static Icon icon(String name, int size, Color color) {
        return new ChatIcon(name, size, color);
    }

    private ChatIcon(String name, int size, Color color) {
        this.name = name;
        this.size = size;
        this.color = color;
    }

    @Override public int getIconWidth() { return size; }
    @Override public int getIconHeight() { return size; }

    @Override
    public void paintIcon(Component component, Graphics graphics, int x, int y) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.translate(x, y);
            g.scale(size / 24.0, size / 24.0);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g.setStroke(OUTLINE);
            g.setColor(color);
            draw(g);
        } finally {
            g.dispose();
        }
    }

    private static Path2D path(double x, double y, double... points) {
        Path2D line = new Path2D.Double();
        line.moveTo(x, y);
        for (int i = 0; i < points.length; i += 2) line.lineTo(points[i], points[i + 1]);
        return line;
    }

    private static void dot(Graphics2D g, double x, double y, double r) {
        g.fill(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r));
    }

    private void draw(Graphics2D g) {
        Path2D p;
        switch (name) {
            case "more":
                for (int x = 5; x <= 19; x += 7) dot(g, x, 12, 1.85);
                break;
            case "compose":
                p = path(13, 3, 7, 3);
                p.quadTo(3, 3, 3, 7);
                p.lineTo(3, 17);
                p.quadTo(3, 21, 7, 21);
                p.lineTo(17, 21);
                p.quadTo(21, 21, 21, 17);
                p.lineTo(21, 11);
                g.draw(p);
                g.draw(path(9, 15, 10, 11, 19, 2, 22, 5, 13, 14, 9, 15));
                g.drawLine(17, 4, 20, 7);
                break;
            case "search":
                g.drawOval(3, 3, 15, 15);
                g.drawLine(16, 16, 21, 21);
                break;
            case "plus":
                g.drawOval(2, 2, 20, 20);
                g.drawLine(7, 12, 17, 12);
                g.drawLine(12, 7, 12, 17);
                break;
            case "photo":
                g.drawRoundRect(3, 3, 18, 18, 6, 6);
                dot(g, 8, 8, 1.7);
                g.draw(path(3, 17, 8, 12, 11, 15, 17, 9, 21, 13));
                break;
            case "sticker":
                p = path(21, 14, 14, 21, 8, 21);
                p.quadTo(3, 21, 3, 16);
                p.lineTo(3, 8);
                p.quadTo(3, 3, 8, 3);
                p.lineTo(16, 3);
                p.quadTo(21, 3, 21, 8);
                p.closePath();
                g.draw(p);
                p = path(14, 21, 14, 17);
                p.quadTo(14, 14, 17, 14);
                p.lineTo(21, 14);
                g.draw(p);
                dot(g, 8, 9, 1.15);
                dot(g, 14, 9, 1.15);
                g.draw(new QuadCurve2D.Double(7.5, 13, 9, 15, 11.5, 14.5));
                break;
            case "gif":
                g.drawRoundRect(2, 2, 20, 20, 7, 7);
                g.setStroke(new BasicStroke(1.55f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(path(9, 8.5, 6, 8.5, 5, 9.5, 5, 14.5, 6, 15.5, 9, 15.5, 9, 12.5, 7.6, 12.5));
                g.draw(path(12, 8.5, 12, 15.5));
                g.draw(path(15, 15.5, 15, 8.5, 19, 8.5));
                g.drawLine(15, 12, 18, 12);
                break;
            case "smile":
                g.drawOval(2, 2, 20, 20);
                dot(g, 8.5, 9.5, 1.35);
                dot(g, 15.5, 9.5, 1.35);
                g.draw(new QuadCurve2D.Double(7, 14, 12, 20, 17, 14));
                break;
            case "like":
                g.drawRoundRect(2, 10, 5, 11, 2, 2);
                p = path(7, 11);
                p.curveTo(11, 9, 10, 2, 12.5, 2);
                p.curveTo(15, 2, 15, 5, 14, 9);
                p.lineTo(19, 9);
                p.quadTo(22.5, 9, 21.5, 13);
                p.lineTo(20, 19);
                p.quadTo(19.5, 21, 17, 21);
                p.lineTo(11, 21);
                p.lineTo(7, 20);
                g.draw(p);
                break;
            case "send":
                g.fill(path(2, 2, 23, 12, 2, 22, 4, 13.5, 16, 12, 4, 10.5));
                break;
            case "info":
                g.drawOval(2, 2, 20, 20);
                dot(g, 12, 7.5, 1.35);
                g.draw(path(10.5, 11, 12, 11, 12, 17));
                break;
            case "bell":
            case "bell-off":
                boolean silent = name.equals("bell-off");
                p = path(9, 21);
                p.quadTo(12, 24, 15, 21);
                p.moveTo(17.5, 18);
                p.lineTo(4, 18);
                p.quadTo(2, 18, 3.5, 16);
                p.quadTo(5, 14.5, 5, 10);
                if (silent) {
                    p.lineTo(5.5, 8);
                    p.moveTo(9, 3.6);
                    p.curveTo(13, 1.5, 19, 4, 19, 10);
                    p.quadTo(19, 13, 20, 14.5);
                    g.drawLine(2, 2, 22, 22);
                } else {
                    p.curveTo(5, 0.5, 19, 0.5, 19, 10);
                    p.quadTo(19, 14.5, 20.5, 16);
                    p.quadTo(22, 18, 20, 18);
                    p.closePath();
                }
                g.draw(p);
                break;
            case "users":
                g.drawOval(5, 4, 8, 8);
                p = path(2, 20);
                p.curveTo(2, 13, 16, 13, 16, 20);
                p.moveTo(16, 4);
                p.curveTo(20.5, 5, 20.5, 11, 16, 12);
                p.moveTo(18, 15.5);
                p.quadTo(22, 16.5, 22, 20);
                g.draw(p);
                break;
            case "lock":
                g.drawRoundRect(4, 10, 16, 12, 6, 6);
                p = path(7, 10, 7, 7);
                p.curveTo(7, 0.5, 17, 0.5, 17, 7);
                p.lineTo(17, 10);
                g.draw(p);
                g.drawLine(12, 15, 12, 17);
                break;
            case "chevron-down":
                g.draw(path(6, 9, 12, 15, 18, 9));
                break;
            case "chevron-right":
                g.draw(path(9, 6, 15, 12, 9, 18));
                break;
            case "close":
                g.drawLine(6, 6, 18, 18);
                g.drawLine(6, 18, 18, 6);
                break;
            case "reply":
                p = path(10, 5, 2, 12, 10, 19, 10, 15);
                p.quadTo(18, 14, 22, 20);
                p.quadTo(22, 8, 10, 9);
                p.closePath();
                g.draw(p);
                break;
            case "back":
                g.draw(path(10, 5, 3, 12, 10, 19));
                g.drawLine(4, 12, 21, 12);
                break;
            case "join":
            case "logout":
                if (name.equals("join")) {
                    g.draw(path(12, 3, 21, 3, 21, 21, 12, 21));
                    g.drawLine(2, 12, 15, 12);
                    g.draw(path(10, 7, 15, 12, 10, 17));
                } else {
                    g.draw(path(12, 3, 3, 3, 3, 21, 12, 21));
                    g.drawLine(9, 12, 22, 12);
                    g.draw(path(17, 7, 22, 12, 17, 17));
                }
                break;
            case "trash":
                g.drawLine(3, 6, 21, 6);
                g.draw(path(9, 6, 9, 3, 15, 3, 15, 6));
                g.draw(path(5, 6, 6, 21, 18, 21, 19, 6));
                g.drawLine(10, 10, 10, 17);
                g.drawLine(14, 10, 14, 17);
                break;
            case "key":
                g.drawOval(2, 12, 10, 10);
                g.drawLine(11, 13, 21, 3);
                g.drawLine(19, 5, 22, 8);
                g.drawLine(15, 9, 17, 11);
                break;
            case "pin":
                g.rotate(Math.PI / 4, 12, 12);
                g.draw(path(6, 3, 18, 3, 16, 6, 16, 11, 19, 15, 5, 15, 8, 11, 8, 6, 6, 3));
                g.drawLine(12, 15, 12, 22);
                break;
            case "link":
                g.rotate(Math.PI / 4, 12, 12);
                p = path(8, 10, 8, 5);
                p.curveTo(8, 0, 16, 0, 16, 5);
                p.lineTo(16, 10);
                g.draw(p);
                g.drawLine(12, 8, 12, 16);
                g.rotate(Math.PI, 12, 12);
                g.draw(p);
                break;
            case "check":
                g.draw(path(4, 12, 10, 18, 20, 6));
                break;
            case "settings":
                g.drawOval(9, 9, 6, 6);
                // Repeat one tooth around the hub.
                p = path(10.5, 2, 13.5, 2, 14, 4.5, 15.9, 5.3, 18.01, 3.87);
                for (int i = 0; i < 8; i++) {
                    g.draw(p);
                    g.rotate(Math.PI / 4, 12, 12);
                }
                break;
            default:
                throw new IllegalArgumentException("Unknown chat icon: " + name);
        }
    }
}
