package academy.common;

import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import javax.imageio.ImageIO;
import javax.swing.Icon;

import academy.data.DataStore;

/**
 * Profile pictures for every user, saved as data/profile_pictures/&lt;username&gt;.png.
 * Uploaded photos are cropped to a square from the centre and resized to 256 x 256,
 * so they are small and always look the same. Users without a photo get a circle with their initials.
 */
public final class ProfilePictures {

    private ProfilePictures() { }

    public static final Path FOLDER = DataStore.DATA_DIR.resolve("profile_pictures");
    public static final long MAX_BYTES = 5L * 1024 * 1024;   // 5 MB
    public static final String[] TYPES = { "jpg", "jpeg", "png", "gif", "bmp" };
    private static final int STORED_SIZE = 256;

    private static Path fileOf(String username) {
        return FOLDER.resolve(username.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]", "_") + ".png");
    }

    public static boolean has(String username) {
        return username != null && Files.isRegularFile(fileOf(username));
    }

    /** @return an error message, or null if the file is a usable picture */
    public static String validate(File f) {
        if (f == null || !f.isFile()) return "Please choose a picture.";
        String name = f.getName().toLowerCase(Locale.ROOT);
        boolean ok = false;
        for (String t : TYPES) if (name.endsWith("." + t)) ok = true;
        if (!ok) return "Only JPG, PNG, GIF or BMP pictures can be used.";
        if (f.length() > MAX_BYTES) return "The picture is too big (max 5 MB).";
        try {
            BufferedImage img = ImageIO.read(f);
            if (img == null) return "This file is not a valid picture.";
            if (img.getWidth() < 32 || img.getHeight() < 32) return "The picture is too small (at least 32 x 32 pixels).";
        } catch (IOException e) {
            return "Could not read the picture: " + e.getMessage();
        }
        return null;
    }

    /** Crops the picture to a centred square, resizes it and saves it for this user. */
    public static void save(String username, File source) throws IOException {
        String problem = validate(source);
        if (problem != null) throw new IOException(problem);
        BufferedImage src = ImageIO.read(source);
        int side = Math.min(src.getWidth(), src.getHeight());
        BufferedImage square = src.getSubimage((src.getWidth() - side) / 2, (src.getHeight() - side) / 2, side, side);

        BufferedImage out = new BufferedImage(STORED_SIZE, STORED_SIZE, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, STORED_SIZE, STORED_SIZE);
        g.drawImage(square, 0, 0, STORED_SIZE, STORED_SIZE, null);
        g.dispose();

        Files.createDirectories(FOLDER);
        ImageIO.write(out, "png", fileOf(username).toFile());
    }

    public static void delete(String username) {
        try { if (username != null) Files.deleteIfExists(fileOf(username)); }
        catch (IOException ignored) { }
    }

    public static BufferedImage load(String username) {
        if (!has(username)) return null;
        try { return ImageIO.read(fileOf(username).toFile()); }
        catch (IOException e) { return null; }
    }

    /** Round avatar: the user's photo, or their initials on a blue circle if there is no photo. */
    public static Icon avatar(String username, String name, int size) {
        BufferedImage photo = load(username);
        return new Icon() {
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
            @Override public void paintIcon(Component c, Graphics g0, int x, int y) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                Ellipse2D circle = new Ellipse2D.Double(x, y, size - 1, size - 1);
                if (photo != null) {
                    g.setClip(circle);
                    g.drawImage(photo, x, y, size, size, null);
                    g.setClip(null);
                } else {
                    g.setColor(Theme.MAIN_BLUE);
                    g.fill(circle);
                    g.setColor(Color.WHITE);
                    g.setFont(Theme.bold(Math.max(9, size * 2 / 5)));
                    String ini = initials(name);
                    FontMetrics fm = g.getFontMetrics();
                    g.drawString(ini, x + (size - fm.stringWidth(ini)) / 2, y + (size + fm.getAscent() - fm.getDescent()) / 2);
                }
                g.setColor(Theme.LIGHT_BLUE);
                g.setStroke(new BasicStroke(Math.max(1f, size / 40f)));
                g.draw(circle);
                g.dispose();
            }
        };
    }

    /** "CELINE TAN SI NING" -> "CT", "Coach Farid" -> "CF". */
    public static String initials(String name) {
        if (name == null || name.trim().isEmpty()) return "?";
        String[] parts = name.trim().split("\\s+");
        String a = parts[0].substring(0, 1);
        String b = parts.length > 1 ? parts[1].substring(0, 1) : "";
        return (a + b).toUpperCase(Locale.ROOT);
    }
}
