package academy.common;

import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;

import javax.swing.Icon;
import javax.swing.JLabel;

/**
 * Academy name and logo, used everywhere in the system (header, login, window icon, receipts).
 * Change the name here and it changes in every window.
 *
 * The logo is drawn in code (a strong man flexing both arms, with a shield on his chest,
 * inside a round badge), so it stays sharp at any size and needs no image file.
 */
public final class Brand {

    private Brand() { }

    public static final String SHORT_NAME = "IronShield";
    public static final String NAME = "IronShield Self Defence Academy";
    public static final String TAGLINE = "Self Defence Academy";
    public static final String SYSTEM_NAME = "Self Defence Academy Management System";
    public static final String COPYRIGHT = "\u00A9 2026 " + NAME + ". All Rights Reserved";

    /** Window title, e.g. "IronShield | Self Defence Academy Management System - Student". */
    public static String windowTitle(String page) {
        return SHORT_NAME + " | " + SYSTEM_NAME + (page == null || page.isEmpty() ? "" : " - " + page);
    }

    /** The logo as a Swing icon of the given height. */
    public static Icon logo(int size) { return new LogoIcon(size); }

    /** A label showing only the logo. */
    public static JLabel logoLabel(int size) { return new JLabel(logo(size)); }

    /** The logo as an image (used for the window / taskbar icon and for exporting a PNG). */
    public static Image logoImage(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        new LogoIcon(size).paintIcon(null, g, 0, 0);
        g.dispose();
        return img;
    }

    /** Draws the logo: a strong man flexing both arms with a shield on his chest, in a round badge. */
    private static final class LogoIcon implements Icon {
        private final int size;

        LogoIcon(int size) { this.size = size; }

        @Override public int getIconWidth() { return size; }
        @Override public int getIconHeight() { return size; }

        @Override
        public void paintIcon(Component c, Graphics g0, int x, int y) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g.translate(x, y);
            double s = size / 100.0;
            g.scale(s, s);

            // round badge with a light ring
            g.setPaint(new GradientPaint(0, 0, Theme.DARK_BLUE, 0, 100, Theme.DARKER_BLUE));
            g.fill(new Ellipse2D.Double(2, 2, 96, 96));
            g.setColor(Theme.MAIN_BLUE);
            g.setStroke(new BasicStroke(4f));
            g.draw(new Ellipse2D.Double(5, 5, 90, 90));

            // ground line
            g.setColor(new Color(255, 255, 255, 70));
            g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Double(28, 86, 72, 86));

            // strong man (white), front view, flexing both arms
            g.setColor(Color.WHITE);
            g.fill(new Ellipse2D.Double(43.5, 17, 13, 14));                                  // head
            g.fill(new Rectangle2D.Double(46.5, 28, 7, 6));                                   // neck
            GeneralPath torso = new GeneralPath();                                            // V-shaped body
            torso.moveTo(33, 34);
            torso.quadTo(50, 30, 67, 34);
            torso.lineTo(63, 44);
            torso.quadTo(58, 54, 57, 62);
            torso.lineTo(43, 62);
            torso.quadTo(42, 54, 37, 44);
            torso.closePath();
            g.fill(torso);
            g.setStroke(new BasicStroke(10f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Double(35, 36, 22, 40));                                        // upper arms
            g.draw(new Line2D.Double(65, 36, 78, 40));
            g.setStroke(new BasicStroke(8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Double(21, 40, 22, 24));                                        // forearms up
            g.draw(new Line2D.Double(79, 40, 78, 24));
            g.fill(new Ellipse2D.Double(25, 30, 12, 10));                                     // biceps
            g.fill(new Ellipse2D.Double(63, 30, 12, 10));
            g.fill(new Ellipse2D.Double(17.5, 17, 9, 9));                                     // fists
            g.fill(new Ellipse2D.Double(73.5, 17, 9, 9));
            GeneralPath hips = new GeneralPath();                                             // shorts
            hips.moveTo(43, 61);
            hips.lineTo(57, 61);
            hips.lineTo(60, 69);
            hips.lineTo(40, 69);
            hips.closePath();
            g.fill(hips);
            g.setStroke(new BasicStroke(9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Double(44.5, 67, 39, 84));                                      // legs
            g.draw(new Line2D.Double(55.5, 67, 61, 84));

            // small shield on his chest (IronShield)
            Path2D sh = shield(43.5, 37, 13, 15);
            g.setPaint(new GradientPaint(0, 37, Theme.MAIN_BLUE, 0, 52, Theme.DARKER_MAIN_BLUE));
            g.fill(sh);

            g.dispose();
        }

        /** Shield outline inside the box (x, y, w, h): curved top, straight sides, point at the bottom. */
        private static Path2D shield(double x, double y, double w, double h) {
            GeneralPath p = new GeneralPath();
            double cx = x + w / 2;
            p.moveTo(x, y + h * 0.12);
            p.quadTo(cx, y - h * 0.02, x + w, y + h * 0.12);
            p.lineTo(x + w, y + h * 0.45);
            p.curveTo(x + w, y + h * 0.75, cx + w * 0.18, y + h * 0.9, cx, y + h);
            p.curveTo(cx - w * 0.18, y + h * 0.9, x, y + h * 0.75, x, y + h * 0.45);
            p.closePath();
            return p;
        }

    }
}
