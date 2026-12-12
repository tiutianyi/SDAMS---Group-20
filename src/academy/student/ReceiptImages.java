package academy.student;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;

import academy.common.UI;
import academy.data.DataStore;

/**
 * Receipt pictures that students upload as proof of payment.
 * The picture is copied into data/receipts/ and named after the payment reference,
 * so it stays available even if the original file is moved or deleted.
 */
public final class ReceiptImages {

    private ReceiptImages() { }

    public static final Path FOLDER = DataStore.DATA_DIR.resolve("receipts");
    public static final long MAX_BYTES = 5L * 1024 * 1024;   // 5 MB
    private static final String[] TYPES = { "jpg", "jpeg", "png", "gif", "bmp" };

    /** Lets the student pick a picture. Returns null if cancelled or the file is not valid (an error is shown). */
    public static File choose(Component parent) {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Upload payment receipt picture");
        fc.setFileFilter(new FileNameExtensionFilter("Pictures (JPG, PNG, GIF, BMP)", TYPES));
        fc.setAcceptAllFileFilterUsed(false);
        if (fc.showOpenDialog(parent) != JFileChooser.APPROVE_OPTION) return null;
        File f = fc.getSelectedFile();
        String problem = validate(f);
        if (problem != null) { UI.error(parent, problem); return null; }
        return f;
    }

    /** @return an error message, or null if the picture is OK */
    public static String validate(File f) {
        if (f == null || !f.isFile()) return "Please choose a receipt picture.";
        String ext = extension(f.getName());
        boolean okType = false;
        for (String t : TYPES) if (t.equals(ext)) okType = true;
        if (!okType) return "Only JPG, PNG, GIF or BMP pictures can be uploaded.";
        if (f.length() > MAX_BYTES) return "The picture is too big (max 5 MB).";
        try {
            if (ImageIO.read(f) == null) return "This file is not a valid picture.";
        } catch (IOException e) {
            return "Could not read the picture: " + e.getMessage();
        }
        return null;
    }

    /** Copies the picture into data/receipts and returns the saved file name (e.g. SDA-2612-0049.png). */
    public static String save(File source, String reference) throws IOException {
        Files.createDirectories(FOLDER);
        String name = reference + "." + extension(source.getName());
        Files.copy(source.toPath(), FOLDER.resolve(name), StandardCopyOption.REPLACE_EXISTING);
        return name;
    }

    /** Loads a saved receipt picture, or null if it is missing. */
    public static BufferedImage load(String fileName) {
        if (fileName == null || fileName.isEmpty()) return null;
        try {
            File f = FOLDER.resolve(fileName).toFile();
            return f.isFile() ? ImageIO.read(f) : null;
        } catch (IOException e) {
            return null;
        }
    }

    /** Small preview that fits inside maxW x maxH. */
    public static ImageIcon thumbnail(BufferedImage img, int maxW, int maxH) {
        double scale = Math.min(1.0, Math.min(maxW / (double) img.getWidth(), maxH / (double) img.getHeight()));
        int w = Math.max(1, (int) (img.getWidth() * scale)), h = Math.max(1, (int) (img.getHeight() * scale));
        return new ImageIcon(img.getScaledInstance(w, h, Image.SCALE_SMOOTH));
    }

    /** Opens the full picture in its own window. */
    public static void showFull(Component parent, String fileName, String title) {
        BufferedImage img = load(fileName);
        if (img == null) { UI.error(parent, "The receipt picture could not be found."); return; }
        Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        JLabel pic = new JLabel(thumbnail(img, screen.width - 200, screen.height - 220));
        JScrollPane sp = new JScrollPane(pic);
        sp.setBorder(null);
        JButton close = UI.button("Close", UI.Kind.SECONDARY);
        JDialog d = UI.dialog(parent, title, sp, close);
        close.addActionListener(e -> d.dispose());
        d.pack();
        d.setLocationRelativeTo(parent);
        d.setVisible(true);
    }

    private static String extension(String name) {
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
