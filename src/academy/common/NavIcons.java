package academy.common;

import java.awt.*;
import java.awt.geom.*;
import java.util.Locale;

import javax.swing.Icon;

/**
 * Small line icons for the sidebar, chosen from the menu label (so every role gets icons
 * without changing their own code). Icons are drawn in code in the label's text colour,
 * so they turn white together with the text when the item is selected.
 */
public final class NavIcons {

    private NavIcons() { }

    private static final int SIZE = 18;

    private enum Kind { GRID, PEOPLE, CLIPBOARD, LIST, CHART, TREND, CALENDAR, CARD, STAR, DUMBBELL, WRENCH, WARNING, PERSON, LOGOUT, DOT }

    /** Picks an icon for a sidebar label, e.g. "Manage Payment" -> card, "Revenue Report" -> rising chart. */
    public static Icon forLabel(String label) {
        String l = label == null ? "" : label.toLowerCase(Locale.ROOT);
        Kind k;
        if (l.contains("overview")) k = Kind.GRID;
        else if (l.contains("logout")) k = Kind.LOGOUT;
        else if (l.contains("profile")) k = Kind.PERSON;
        else if (l.contains("revenue")) k = Kind.TREND;
        else if (l.contains("record")) k = Kind.LIST;
        else if (l.contains("report") || l.contains("statistic")) k = Kind.CHART;
        else if (l.contains("student") || l.contains("staff") || l.contains("administrator")) k = Kind.PEOPLE;
        else if (l.contains("manage attendance")) k = Kind.CLIPBOARD;
        else if (l.contains("book") || l.contains("schedule") || l.contains("class")) k = Kind.CALENDAR;
        else if (l.contains("payment")) k = Kind.CARD;
        else if (l.contains("rating")) k = Kind.STAR;
        else if (l.contains("equipment")) k = Kind.DUMBBELL;
        else if (l.contains("issue")) k = Kind.WARNING;
        else if (l.contains("facilit") || l.contains("problem")) k = Kind.WRENCH;
        else k = Kind.DOT;
        return new LineIcon(k);
    }

    private static final class LineIcon implements Icon {
        private final Kind kind;

        LineIcon(Kind kind) { this.kind = kind; }

        @Override public int getIconWidth() { return SIZE; }
        @Override public int getIconHeight() { return SIZE; }

        @Override
        public void paintIcon(Component c, Graphics g0, int x, int y) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g.translate(x, y);
            g.scale(SIZE / 24.0, SIZE / 24.0);              // icons are designed on a 24 x 24 grid
            g.setColor(c == null ? Theme.WHITE : c.getForeground());
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            switch (kind) {
                case GRID:
                    for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++)
                        g.draw(new RoundRectangle2D.Double(3 + i * 10, 3 + j * 10, 8, 8, 2.5, 2.5));
                    break;
                case PEOPLE:
                    g.draw(new Ellipse2D.Double(5, 4, 7, 7));
                    g.draw(arc(2, 14, 13, 12));
                    g.draw(new Arc2D.Double(13.5, 5, 6, 6, -60, 240, Arc2D.OPEN));
                    g.draw(new Arc2D.Double(15, 14, 8, 10, 0, 90, Arc2D.OPEN));
                    break;
                case PERSON:
                    g.draw(new Ellipse2D.Double(8, 3, 8, 8));
                    g.draw(arc(4, 14, 16, 14));
                    break;
                case CLIPBOARD:
                    g.draw(new RoundRectangle2D.Double(5, 4, 14, 17, 3, 3));
                    g.draw(new RoundRectangle2D.Double(9, 2.5, 6, 3.5, 1.5, 1.5));
                    g.draw(poly(8.5, 13, 11, 15.5, 15.5, 10.5));
                    break;
                case LIST:
                    g.draw(new RoundRectangle2D.Double(4, 3, 16, 18, 3, 3));
                    for (int i = 0; i < 3; i++) {
                        g.draw(new Line2D.Double(8, 8.5 + i * 4, 8, 8.5 + i * 4));
                        g.draw(new Line2D.Double(11, 8.5 + i * 4, 16.5, 8.5 + i * 4));
                    }
                    break;
                case CHART:
                    g.draw(new Line2D.Double(3, 21, 21, 21));
                    g.draw(new Line2D.Double(6.5, 17.5, 6.5, 12));
                    g.draw(new Line2D.Double(12, 17.5, 12, 6));
                    g.draw(new Line2D.Double(17.5, 17.5, 17.5, 9.5));
                    break;
                case TREND:
                    g.draw(new Line2D.Double(3, 21, 21, 21));
                    g.draw(poly(4, 16.5, 9, 11.5, 13, 14.5, 20, 6.5));
                    g.draw(poly(15.5, 6.5, 20, 6.5, 20, 11));
                    break;
                case CALENDAR:
                    g.draw(new RoundRectangle2D.Double(3.5, 5, 17, 15.5, 3, 3));
                    g.draw(new Line2D.Double(3.5, 10, 20.5, 10));
                    g.draw(new Line2D.Double(8, 3, 8, 6.5));
                    g.draw(new Line2D.Double(16, 3, 16, 6.5));
                    g.fill(new Ellipse2D.Double(7, 13, 2.6, 2.6));
                    g.fill(new Ellipse2D.Double(11, 13, 2.6, 2.6));
                    break;
                case CARD:
                    g.draw(new RoundRectangle2D.Double(2.5, 5.5, 19, 13, 3, 3));
                    g.draw(new Line2D.Double(2.5, 10, 21.5, 10));
                    g.draw(new Line2D.Double(6, 14.5, 10, 14.5));
                    break;
                case STAR:
                    g.draw(star(12, 12.5, 9.5, 4));
                    break;
                case DUMBBELL:
                    g.draw(new Line2D.Double(7, 12, 17, 12));
                    g.draw(new RoundRectangle2D.Double(3.5, 7, 3.5, 10, 1.5, 1.5));
                    g.draw(new RoundRectangle2D.Double(17, 7, 3.5, 10, 1.5, 1.5));
                    g.draw(new Line2D.Double(1.5, 10, 1.5, 14));
                    g.draw(new Line2D.Double(22.5, 10, 22.5, 14));
                    break;
                case WRENCH:
                    g.draw(new Line2D.Double(4.5, 19.5, 12.5, 11.5));
                    g.draw(new Arc2D.Double(11, 3, 10, 10, 135, 270, Arc2D.OPEN));
                    break;
                case WARNING:
                    g.draw(poly(12, 3, 21.5, 20, 2.5, 20, 12, 3));
                    g.draw(new Line2D.Double(12, 9.5, 12, 13.5));
                    g.fill(new Ellipse2D.Double(10.9, 15.8, 2.2, 2.2));
                    break;
                case LOGOUT:
                    g.draw(poly(10, 4, 5, 4, 5, 20, 10, 20));
                    g.draw(new Line2D.Double(9.5, 12, 20, 12));
                    g.draw(poly(16, 8, 20, 12, 16, 16));
                    break;
                default:
                    g.fill(new Ellipse2D.Double(9, 9, 6, 6));
            }
            g.dispose();
        }

        /** Shoulders of a person: half ellipse opening downwards. */
        private static Shape arc(double x, double y, double w, double h) {
            return new Arc2D.Double(x, y, w, h, 0, 180, Arc2D.OPEN);
        }

        private static Path2D poly(double... xy) {
            Path2D p = new Path2D.Double();
            p.moveTo(xy[0], xy[1]);
            for (int i = 2; i + 1 < xy.length; i += 2) p.lineTo(xy[i], xy[i + 1]);
            return p;
        }

        private static Path2D star(double cx, double cy, double outer, double inner) {
            Path2D p = new Path2D.Double();
            for (int i = 0; i < 10; i++) {
                double r = i % 2 == 0 ? outer : inner;
                double a = Math.PI / 2 + i * Math.PI / 5;
                double px = cx + r * Math.cos(a), py = cy - r * Math.sin(a);
                if (i == 0) p.moveTo(px, py); else p.lineTo(px, py);
            }
            p.closePath();
            return p;
        }
    }
}
