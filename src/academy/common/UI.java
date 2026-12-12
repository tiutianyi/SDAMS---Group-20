package academy.common;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.*;

/**
 * Small factory of styled Swing components so every page looks the same.
 */
public final class UI {

    private UI() { }

    /* =================== Buttons =================== */

    public enum Kind { PRIMARY, SECONDARY, DANGER, OUTLINE }

    /** Flat rounded button that keeps our colours on every Look and Feel. */
    public static class FlatButton extends JButton {
        private final Kind kind;
        private boolean hover;

        public FlatButton(String text, Kind kind) {
            super(text);
            this.kind = kind;
            setFont(Theme.bold(12));
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(8, 16, 8, 16));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color bg, fg;
            if (!isEnabled()) { bg = Theme.BLUE_GRAY; fg = Theme.WHITE; }
            else switch (kind) {
                case SECONDARY: bg = hover ? Theme.BLUE_GRAY : Theme.LIGHT_BLUE; fg = Theme.DARKER_BLUE; break;
                case DANGER: bg = hover ? Theme.hsl(0, 70, 38) : Theme.ABSENT; fg = Theme.WHITE; break;
                case OUTLINE: bg = hover ? Theme.LIGHT_BLUE : Theme.WHITE; fg = Theme.DARKER_MAIN_BLUE; break;
                default: bg = hover ? Theme.DARKER_MAIN_BLUE : Theme.MAIN_BLUE; fg = Theme.WHITE;
            }
            g2.setColor(bg);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            if (kind == Kind.OUTLINE && isEnabled()) {
                // drawn 1 pixel inside the edge with a slightly thicker line, so no side is cut off
                // when Windows display scaling is 125% / 150%
                g2.setColor(Theme.MAIN_BLUE);
                g2.setStroke(new BasicStroke(1.5f));
                g2.draw(new java.awt.geom.RoundRectangle2D.Double(1, 1, getWidth() - 2.5, getHeight() - 2.5, 10, 10));
            }
            g2.dispose();
            setForeground(fg);
            super.paintComponent(g);
        }
    }

    public static JButton button(String text) { return new FlatButton(text, Kind.PRIMARY); }
    public static JButton button(String text, Kind kind) { return new FlatButton(text, kind); }

    /* =================== Labels & inputs =================== */

    public static JLabel title(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.bold(22));
        l.setForeground(Theme.DARKER_BLUE);
        return l;
    }

    public static JLabel subtitle(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.font(13));
        l.setForeground(Theme.GRAY);
        return l;
    }

    public static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.bold(11));
        l.setForeground(Theme.GRAY);
        return l;
    }

    public static JTextField textField(int cols) {
        JTextField f = new JTextField(cols);
        styleInput(f);
        return f;
    }

    public static <T> JComboBox<T> combo() {
        // never let the box be shorter than the Look and Feel needs, or its bottom line is cut off on Windows
        JComboBox<T> c = new JComboBox<T>() {
            @Override public Dimension getPreferredSize() {
                Dimension set = super.getPreferredSize();
                Dimension natural = getUI() == null ? set : getUI().getPreferredSize(this);
                return new Dimension(set.width, Math.max(set.height, natural.height + 2));
            }
        };
        c.setFont(Theme.font(13));
        c.setBackground(Theme.WHITE);
        // draw our own border (same as text fields): the Windows border loses its right edge at 125% / 150% scaling
        c.setBorder(BorderFactory.createLineBorder(Theme.BLUE_GRAY, 1, true));
        c.setPreferredSize(new Dimension(170, 34));
        return c;
    }

    public static void styleInput(JComponent c) {
        c.setFont(Theme.font(13));
        c.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BLUE_GRAY, 1, true), new EmptyBorder(6, 8, 6, 8)));
        c.setPreferredSize(new Dimension(Math.max(c.getPreferredSize().width, 170), 34));
    }

    /** Date picker spinner shown as "08 Dec 2026". */
    public static JSpinner dateSpinner(LocalDate initial) {
        JSpinner s = new JSpinner(new SpinnerDateModel());
        s.setEditor(new JSpinner.DateEditor(s, "dd MMM yyyy"));
        s.setFont(Theme.font(13));
        s.setPreferredSize(new Dimension(150, 34));
        setDate(s, initial);
        return s;
    }

    public static LocalDate getDate(JSpinner s) {
        return ((Date) s.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    public static void setDate(JSpinner s, LocalDate d) {
        s.setValue(Date.from(d.atStartOfDay(ZoneId.systemDefault()).toInstant()));
    }

    /** Run an action whenever the text in a field changes (for live search). */
    public static void onChange(JTextField f, Runnable r) {
        f.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { r.run(); }
            public void removeUpdate(DocumentEvent e) { r.run(); }
            public void changedUpdate(DocumentEvent e) { r.run(); }
        });
    }

    /** A small label stacked above an input, like the web filters. */
    public static JPanel field(String label, JComponent input) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setOpaque(false);
        // small margin so 1-pixel borders are not cut off when Windows display scaling is 125% / 150%
        p.setBorder(new EmptyBorder(1, 1, 2, 1));
        p.add(label(label), BorderLayout.NORTH);
        p.add(input, BorderLayout.CENTER);
        return p;
    }

    /** Row of filters / buttons. */
    public static JPanel toolbar(JComponent... items) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        p.setOpaque(false);
        for (JComponent c : items) p.add(c);
        return p;
    }

    /* =================== Cards & panels =================== */

    /** Summary card with a coloured left border. Returns the value label so pages can update it. */
    public static JLabel statCard(JPanel parent, String label, Color accent) {
        JPanel card = new JPanel(new BorderLayout(0, 2));
        card.setBackground(Theme.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createCompoundBorder(new MatteBorder(1, 0, 1, 1, Theme.LIGHT_BLUE),
                        new MatteBorder(0, 5, 0, 0, accent)),
                new EmptyBorder(12, 14, 12, 14)));
        JLabel l = new JLabel(label);
        l.setFont(Theme.font(12));
        l.setForeground(Theme.GRAY);
        JLabel v = new JLabel("0");
        v.setFont(Theme.bold(24));
        v.setForeground(Theme.DARKER_BLUE);
        card.add(l, BorderLayout.NORTH);
        card.add(v, BorderLayout.CENTER);
        parent.add(card);
        return v;
    }

    public static JPanel cardRow(int columns) {
        JPanel p = new JPanel(new GridLayout(0, columns, 14, 14));
        p.setOpaque(false);
        return p;
    }

    /** Bordered section with a heading (e.g. "Recent Attendance"). */
    public static JPanel section(String heading, JComponent body) {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBackground(Theme.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.LIGHT_BLUE, 1, true), new EmptyBorder(14, 16, 14, 16)));
        JLabel h = new JLabel(heading);
        h.setFont(Theme.bold(15));
        h.setForeground(Theme.DARKER_BLUE);
        p.add(h, BorderLayout.NORTH);
        p.add(body, BorderLayout.CENTER);
        return p;
    }

    /** Page wrapper: title + subtitle on top, content below, white background. */
    public static JPanel page(String title, String subtitle, JComponent content) {
        JPanel p = new JPanel(new BorderLayout(0, 18));
        p.setBackground(Theme.WHITE);
        p.setBorder(new EmptyBorder(24, 30, 20, 30));
        JPanel head = new JPanel(new GridLayout(2, 1));
        head.setOpaque(false);
        head.add(title(title));
        head.add(subtitle(subtitle));
        p.add(head, BorderLayout.NORTH);
        p.add(content, BorderLayout.CENTER);
        return p;
    }

    /** Vertical stack of components with gaps. */
    public static JPanel stack(JComponent... items) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        for (int i = 0; i < items.length; i++) {
            items[i].setAlignmentX(Component.LEFT_ALIGNMENT);
            p.add(items[i]);
            if (i < items.length - 1) p.add(Box.createVerticalStrut(16));
        }
        return p;
    }

    /* =================== Tables =================== */

    /** Read-only table model. */
    public static DefaultTableModel model(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
    }

    public static JTable table(TableModel model) {
        JTable t = new JTable(model);
        styleTable(t);
        return t;
    }

    public static void styleTable(JTable t) {
        t.setFont(Theme.font(13));
        t.setRowHeight(34);
        t.setShowVerticalLines(false);
        t.setGridColor(Theme.LIGHT_BLUE);
        t.setSelectionBackground(Theme.LIGHT_BLUE);
        t.setSelectionForeground(Theme.BLACK);
        t.setFillsViewportHeight(true);
        t.setIntercellSpacing(new Dimension(0, 1));
        t.getTableHeader().setReorderingAllowed(false);
        t.setAutoCreateRowSorter(false);

        JTableHeader h = t.getTableHeader();
        h.setPreferredSize(new Dimension(h.getPreferredSize().width, 38));
        h.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tb, Object v, boolean s, boolean f, int r, int c) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(tb, v, s, f, r, c);
                l.setBackground(Theme.DARK_BLUE);
                l.setForeground(Theme.WHITE);
                l.setFont(Theme.bold(12));
                l.setBorder(new EmptyBorder(0, 10, 0, 10));
                return l;
            }
        });

        DefaultTableCellRenderer padded = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tb, Object v, boolean s, boolean f, int r, int c) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(tb, v, s, false, r, c);
                l.setBorder(new EmptyBorder(0, 10, 0, 10));
                if (!s) l.setBackground(Theme.WHITE);
                return l;
            }
        };
        t.setDefaultRenderer(Object.class, padded);
    }

    /** Draws the status text as a coloured pill (Present / Absent / Late ...). */
    public static class BadgeRenderer extends DefaultTableCellRenderer {
        private String status = "";
        private boolean selected;

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
            super.getTableCellRendererComponent(t, v, s, false, r, c);
            status = v == null ? "" : v.toString();
            selected = s;
            setText("");
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(selected ? Theme.LIGHT_BLUE : Theme.WHITE);
            g2.fillRect(0, 0, getWidth(), getHeight());
            if (!status.isEmpty()) {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setFont(Theme.bold(11));
                FontMetrics fm = g2.getFontMetrics();
                String key = status.replaceAll("[^A-Za-z]", "");
                String colorKey = key.isEmpty() ? currentColorKey : key;
                int w = fm.stringWidth(status) + 20, h = 22, y = (getHeight() - h) / 2;
                g2.setColor(Theme.statusBg(colorKey));
                g2.fillRoundRect(10, y, w, h, h, h);
                g2.setColor(Theme.statusFg(colorKey));
                g2.drawString(status, 20, y + (h + fm.getAscent() - fm.getDescent()) / 2);
            }
            g2.dispose();
        }

        /** For number-only columns (e.g. a Present count) the colour comes from here. */
        private String currentColorKey = "";
        public BadgeRenderer() { }
        public BadgeRenderer(String fixedColorKey) { currentColorKey = fixedColorKey; }
    }

    /** Scroll pane without heavy borders. */
    public static JScrollPane scroll(JComponent c) {
        JScrollPane sp = new JScrollPane(c);
        sp.setBorder(BorderFactory.createLineBorder(Theme.LIGHT_BLUE));
        sp.getViewport().setBackground(Theme.WHITE);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        return sp;
    }

    public static void setColumnWidths(JTable t, int... widths) {
        for (int i = 0; i < widths.length && i < t.getColumnCount(); i++) {
            t.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
    }

    /** Fill a combo with an "All ..." first item followed by the given values. */
    public static void fillCombo(JComboBox<String> c, String allLabel, List<String> values) {
        c.removeAllItems();
        if (allLabel != null) c.addItem(allLabel);
        for (String v : values) c.addItem(v);
    }

    public static void onSelect(JComboBox<?> c, Runnable r) { c.addActionListener(e -> r.run()); }

    /* =================== Dialogs =================== */

    /** Modal dialog with a dark blue header bar, a body and a button row. */
    public static JDialog dialog(Component owner, String title, JComponent body, JButton... buttons) {
        Window w = owner == null ? null : SwingUtilities.getWindowAncestor(owner);
        JDialog d = new JDialog(w, title, Dialog.ModalityType.APPLICATION_MODAL);
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.WHITE);

        JLabel head = new JLabel(title);
        head.setOpaque(true);
        head.setBackground(Theme.DARK_BLUE);
        head.setForeground(Theme.WHITE);
        head.setFont(Theme.bold(15));
        head.setBorder(new EmptyBorder(14, 20, 14, 20));
        root.add(head, BorderLayout.NORTH);

        body.setBorder(new EmptyBorder(18, 20, 18, 20));
        body.setBackground(Theme.WHITE);
        root.add(body, BorderLayout.CENTER);

        JPanel foot = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 12));
        foot.setBackground(Theme.WHITE);
        foot.setBorder(new MatteBorder(1, 0, 0, 0, Theme.LIGHT_BLUE));
        for (JButton b : buttons) foot.add(b);
        root.add(foot, BorderLayout.SOUTH);

        d.setContentPane(root);
        d.pack();
        d.setLocationRelativeTo(w);
        return d;
    }

    /** "Label : value" grid used by View dialogs. */
    public static JPanel details(String... labelValuePairs) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.anchor = GridBagConstraints.WEST;
        g.insets = new Insets(4, 0, 4, 18);
        for (int i = 0; i + 1 < labelValuePairs.length; i += 2) {
            g.gridy = i / 2;
            g.gridx = 0;
            JLabel k = new JLabel(labelValuePairs[i]);
            k.setFont(Theme.bold(13));
            k.setForeground(Theme.GRAY);
            p.add(k, g);
            g.gridx = 1;
            JLabel v = new JLabel(labelValuePairs[i + 1]);
            v.setFont(Theme.font(13));
            p.add(v, g);
        }
        return p;
    }

    /** Simple info / error / confirm popups. */
    public static void info(Component parent, String msg) {
        JOptionPane.showMessageDialog(parent, msg, Brand.SHORT_NAME, JOptionPane.INFORMATION_MESSAGE);
    }

    public static void error(Component parent, String msg) {
        JOptionPane.showMessageDialog(parent, msg, Brand.SHORT_NAME, JOptionPane.WARNING_MESSAGE);
    }

    public static boolean confirm(Component parent, String msg) {
        return JOptionPane.showConfirmDialog(parent, msg, "Please Confirm",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    /** Close a dialog from inside one of its buttons. */
    public static Consumer<JDialog> closer() { return JDialog::dispose; }
}
