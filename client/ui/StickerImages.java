package client.ui;

import javax.swing.ImageIcon;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.io.File;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;

final class StickerImages {
    private StickerImages() {}

    static ImageIcon load(String path) {
        if (path == null || path.isEmpty()) return null;
        if (path.startsWith("http://") || path.startsWith("https://")) {
            try {
                return valid(new ImageIcon(URI.create(path).toURL()));
            } catch (IllegalArgumentException | MalformedURLException ex) {
                return null;
            }
        }

        // Older Swing messages include web/ or client/ before stickers/.
        String name = path.replaceFirst("^/?(?:(?:web|client)/)?", "");
        if (!name.startsWith("stickers/") || name.contains("..") || name.contains("\\")) return null;
        String[] candidates = {"client/" + name, "web/" + name, name};
        for (String candidate : candidates) {
            URL resource = StickerImages.class.getResource("/" + candidate);
            if (resource != null) return valid(new ImageIcon(resource));
        }
        // Some IDE builds only copy class files to their output folder.
        for (String candidate : candidates) {
            File file = new File(candidate);
            if (file.isFile()) return valid(new ImageIcon(file.getAbsolutePath()));
        }
        return null;
    }

    private static ImageIcon valid(ImageIcon image) {
        return image.getIconWidth() > 0 && image.getIconHeight() > 0 ? image : null;
    }

    static ImageIcon thumbnail(ImageIcon image, int maxSize) {
        if (image == null || valid(image) == null || maxSize <= 0) return null;
        int longest = Math.max(image.getIconWidth(), image.getIconHeight());
        if (longest <= maxSize) return image;
        double scale = (double) maxSize / longest;
        int width = Math.max(1, (int) Math.round(image.getIconWidth() * scale));
        int height = Math.max(1, (int) Math.round(image.getIconHeight() * scale));

        // Scale at paint time so the component still observes every GIF frame.
        return new ImageIcon(image.getImage()) {
            @Override public int getIconWidth() { return width; }
            @Override public int getIconHeight() { return height; }

            @Override public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D copy = (Graphics2D) g.create();
                copy.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                copy.drawImage(getImage(), x, y, width, height, c);
                copy.dispose();
            }
        };
    }
}
