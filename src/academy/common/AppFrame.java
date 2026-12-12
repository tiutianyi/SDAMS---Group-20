package academy.common;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * Main window layout from the team template:
 *  header (logo + name) on top, sidebar on the left with Profile / Logout
 *  at the bottom, page content in the middle, footer links at the bottom.
 *
 * Each role (Attendance Officer, Student ...) extends this class and calls addPage().
 */
public abstract class AppFrame extends JFrame {

    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final JPanel navList = new JPanel();
    private final Map<String, NavItem> navItems = new LinkedHashMap<>();
    private final Map<String, Page> pages = new LinkedHashMap<>();

    protected AppFrame(String roleName) {
        super("Self Defence Academy Management System - " + roleName);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1100, 700));
        setSize(1280, 800);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.add(buildHeader(roleName), BorderLayout.NORTH);
        root.add(buildSidebar(), BorderLayout.WEST);
        content.setBackground(Theme.WHITE);
        root.add(content, BorderLayout.CENTER);
        root.add(buildFooter(), BorderLayout.SOUTH);
        setContentPane(root);
    }

    /* ---------- header ---------- */
    private JComponent buildHeader(String roleName) {
        JPanel h = new JPanel(new BorderLayout());
        h.setBackground(Theme.WHITE);
        h.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 2, 0, Theme.LIGHT_BLUE), new EmptyBorder(14, 24, 14, 24)));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setOpaque(false);
        JLabel logo = new JLabel("SD", SwingConstants.CENTER) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.MAIN_BLUE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        logo.setPreferredSize(new Dimension(32, 32));
        logo.setForeground(Theme.WHITE);
        logo.setFont(Theme.bold(14));
        JLabel name = new JLabel("Self Defence Academy");
        name.setFont(Theme.bold(18));
        name.setForeground(Theme.DARKER_BLUE);
        left.add(logo);
        left.add(name);

        // show who is logged in, e.g. "Attendance Officer  |  Logged in as O001"
        academy.login.UserAccount user = academy.login.AuthService.currentUser();
        JLabel role = new JLabel(user == null ? roleName
                : roleName + "   |   Logged in as " + user.getLinkedId());
        role.setFont(Theme.font(13));
        role.setForeground(Theme.GRAY);

        h.add(left, BorderLayout.WEST);
        h.add(role, BorderLayout.EAST);
        return h;
    }

    /* ---------- sidebar ---------- */
    private JComponent buildSidebar() {
        JPanel side = new JPanel(new BorderLayout());
        side.setBackground(Theme.DARKER_BLUE);
        side.setPreferredSize(new Dimension(230, 0));

        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));
        navList.setOpaque(false);
        navList.setBorder(new EmptyBorder(36, 0, 0, 0));
        side.add(navList, BorderLayout.NORTH);

        JPanel bottom = new JPanel();
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));
        Color bottomBg = Theme.hsl(240, 60, 16);
        bottom.setBackground(bottomBg);
        bottom.setBorder(new EmptyBorder(6, 0, 6, 0));
        bottom.add(new NavItem("Profile", this::onProfile, bottomBg));
        bottom.add(new NavItem("Logout", this::onLogout, bottomBg));
        side.add(bottom, BorderLayout.SOUTH);
        return side;
    }

    /* ---------- footer ---------- */
    private JComponent buildFooter() {
        JPanel f = new JPanel(new GridLayout(2, 1));
        f.setBackground(Theme.DARKER_BLUE);
        f.setBorder(new EmptyBorder(8, 20, 8, 20));
        // clickable links: About Us | Help & Support | Privacy Policy | Terms & Conditions
        JPanel links = InfoPages.linkRow(Theme.WHITE, 12, FlowLayout.RIGHT);
        JLabel copy = new JLabel("\u00A9 2026 Self Defence Academy. All Rights Reserved", SwingConstants.RIGHT);
        copy.setFont(Theme.font(10));
        copy.setForeground(Theme.BLUE_GRAY);
        f.add(links);
        f.add(copy);
        return f;
    }

    /* ---------- pages ---------- */

    /** Adds a page to the sidebar and the content area. The first page added is shown first. */
    protected void addPage(String key, String label, Page page) {
        pages.put(key, page);
        content.add(page.getComponent(), key);
        NavItem item = new NavItem(label, () -> showPage(key));
        navItems.put(key, item);
        navList.add(item);
        if (pages.size() == 1) showPage(key);
    }

    /** Switches to a page and refreshes its data. */
    public void showPage(String key) {
        Page p = pages.get(key);
        if (p == null) return;
        p.refresh();
        cards.show(content, key);
        navItems.forEach((k, item) -> item.setActive(k.equals(key)));
    }

    /** What the Profile button does (each role decides). */
    protected abstract void onProfile();

    /** Logout returns to the role selection window. */
    protected void onLogout() {
        if (UI.confirm(this, "Are you sure you want to log out?")) {
            dispose();
            academy.login.AuthService.logout();
            academy.Main.showLauncher();
        }
    }

    /* ---------- sidebar item ---------- */
    private static class NavItem extends JLabel {
        private boolean active;
        private boolean hover;
        private final Color baseBg;

        NavItem(String text, Runnable onClick) { this(text, onClick, Theme.DARKER_BLUE); }

        NavItem(String text, Runnable onClick, Color baseBg) {
            super(text);
            setFont(Theme.bold(13));
            setForeground(Theme.LIGHT_BLUE);
            setBorder(new EmptyBorder(0, 24, 0, 10));
            setOpaque(true);
            this.baseBg = baseBg;
            setBackground(baseBg);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
            setPreferredSize(new Dimension(230, 46));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { onClick.run(); }
                @Override public void mouseEntered(MouseEvent e) { hover = true; paintState(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; paintState(); }
            });
        }

        void setActive(boolean a) { active = a; paintState(); }

        private void paintState() {
            if (active) { setBackground(Theme.MAIN_BLUE); setForeground(Theme.WHITE); }
            else if (hover) { setBackground(Theme.DARK_BLUE); setForeground(Theme.WHITE); }
            else { setBackground(baseBg); setForeground(Theme.LIGHT_BLUE); }
        }
    }
}
