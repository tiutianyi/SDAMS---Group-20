package academy.login;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Arrays;

import javax.swing.*;
import javax.swing.border.EmptyBorder;

import academy.admin.AdministratorFrame;
import academy.attendance.AttendanceOfficerFrame;
import academy.common.InfoPages;
import academy.common.Theme;
import academy.common.UI;
import academy.data.DataStore;
import academy.facilities.FacilitiesOfficerFrame;
import academy.instructor.CancelledSessionStore;
import academy.instructor.InstructorFrame;
import academy.manager.ManagerFrame;
import academy.student.StudentFrame;

/**
 * Login screen for all six roles. The role is worked out from the username,
 * and the user is sent to their own role's window only (role-based access).
 */
public class LoginFrame extends JFrame {

    private final JTextField username = new JTextField(22);
    private final JPasswordField password = new JPasswordField(22);
    private final JLabel message = new JLabel(" ");
    private final char echo;

    public LoginFrame() {
        super("Self Defence Academy Management System - Login");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(900, 580));
        echo = password.getEchoChar();

        JPanel root = new JPanel(new BorderLayout());
        root.add(buildBrandPanel(), BorderLayout.WEST);
        root.add(buildFormPanel(), BorderLayout.CENTER);
        setContentPane(root);
        pack();
        setSize(960, 620);
        setLocationRelativeTo(null);
    }

    /* ------------------------------ left side ------------------------------ */

    private JComponent buildBrandPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(Theme.DARKER_BLUE);
        p.setPreferredSize(new Dimension(380, 0));
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0; g.anchor = GridBagConstraints.WEST; g.insets = new Insets(0, 40, 0, 30);

        JLabel logo = new JLabel("SD", SwingConstants.CENTER) {
            @Override protected void paintComponent(Graphics gr) {
                Graphics2D g2 = (Graphics2D) gr.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.MAIN_BLUE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g2.dispose();
                super.paintComponent(gr);
            }
        };
        logo.setPreferredSize(new Dimension(58, 58));
        logo.setForeground(Theme.WHITE);
        logo.setFont(Theme.bold(22));
        p.add(logo, g);

        JLabel name = new JLabel("<html>Self Defence<br>Academy</html>");
        name.setFont(Theme.bold(28));
        name.setForeground(Theme.WHITE);
        g.insets = new Insets(18, 40, 0, 30);
        p.add(name, g);

        JLabel tag = new JLabel("<html>Management System for classes, bookings,<br>attendance, payments and facilities.</html>");
        tag.setFont(Theme.font(13));
        tag.setForeground(Theme.BLUE_GRAY);
        g.insets = new Insets(10, 40, 26, 30);
        p.add(tag, g);

        g.insets = new Insets(4, 40, 4, 30);
        for (Role r : Role.values()) {
            JLabel l = new JLabel("\u2022  " + r.getDisplayName());
            l.setFont(Theme.font(13));
            l.setForeground(Theme.LIGHT_BLUE);
            p.add(l, g);
        }
        return p;
    }

    /* ------------------------------ right side ------------------------------ */

    private JComponent buildFormPanel() {
        JPanel outer = new JPanel(new BorderLayout());
        outer.setBackground(Theme.WHITE);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0; g.fill = GridBagConstraints.HORIZONTAL; g.weightx = 1;
        g.insets = new Insets(0, 0, 4, 0);

        JLabel title = new JLabel("Welcome back");
        title.setFont(Theme.bold(26));
        title.setForeground(Theme.DARKER_BLUE);
        form.add(title, g);
        JLabel sub = UI.subtitle("Log in with your username and password.");
        g.insets = new Insets(0, 0, 22, 0);
        form.add(sub, g);

        UI.styleInput(username);
        UI.styleInput(password);
        username.setPreferredSize(new Dimension(340, 40));
        password.setPreferredSize(new Dimension(340, 40));
        username.setToolTipText("Your ID (e.g. S001, I001, O001, F001), administrator username, or \"manager\"");

        g.insets = new Insets(0, 0, 4, 0);
        form.add(UI.label("USERNAME"), g);
        g.insets = new Insets(0, 0, 4, 0);
        form.add(username, g);
        JLabel hint = UI.subtitle("e.g. S001 (student), I001 (instructor), O001 / F001 (officers)");
        hint.setFont(Theme.font(11));
        g.insets = new Insets(0, 0, 14, 0);
        form.add(hint, g);

        g.insets = new Insets(0, 0, 4, 0);
        form.add(UI.label("PASSWORD"), g);
        form.add(password, g);

        JCheckBox show = new JCheckBox("Show password");
        show.setFont(Theme.font(12));
        show.setOpaque(false);
        show.setForeground(Theme.GRAY);
        show.addActionListener(e -> password.setEchoChar(show.isSelected() ? (char) 0 : echo));
        g.insets = new Insets(2, 0, 8, 0);
        form.add(show, g);

        message.setFont(Theme.font(12));
        message.setForeground(Theme.ABSENT);
        g.insets = new Insets(0, 0, 8, 0);
        form.add(message, g);

        JButton login = UI.button("LOG IN");
        login.setFont(Theme.bold(14));
        login.setPreferredSize(new Dimension(340, 44));
        login.addActionListener(e -> doLogin());
        getRootPane().setDefaultButton(login);
        g.insets = new Insets(0, 0, 12, 0);
        form.add(login, g);

        JLabel change = new JLabel("Change Password", SwingConstants.CENTER);
        change.setFont(Theme.bold(12));
        change.setForeground(Theme.DARKER_MAIN_BLUE);
        change.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        change.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { ChangePasswordDialog.open(LoginFrame.this, username.getText().trim()); }
        });
        form.add(change, g);

        JLabel forgot = UI.subtitle("Forgot your password? Please contact the Administrator.");
        forgot.setHorizontalAlignment(SwingConstants.CENTER);
        forgot.setFont(Theme.font(11));
        form.add(forgot, g);

        JPanel centre = new JPanel(new GridBagLayout());
        centre.setOpaque(false);
        centre.add(form);
        outer.add(centre, BorderLayout.CENTER);

        JPanel footer = new JPanel(new GridLayout(2, 1));
        footer.setOpaque(false);
        footer.setBorder(new EmptyBorder(0, 20, 14, 20));
        footer.add(InfoPages.linkRow(Theme.GRAY, 11, FlowLayout.CENTER));
        JLabel copy = new JLabel("\u00A9 2026 Self Defence Academy. All Rights Reserved", SwingConstants.CENTER);
        copy.setFont(Theme.font(10));
        copy.setForeground(Theme.BLUE_GRAY);
        footer.add(copy);
        outer.add(footer, BorderLayout.SOUTH);
        return outer;
    }

    /* ------------------------------ login ------------------------------ */

    private void doLogin() {
        char[] pw = password.getPassword();
        AuthService.LoginResult r = AuthService.login(username.getText(), pw);
        Arrays.fill(pw, '\0');
        if (!r.success()) {
            message.setText(r.error);
            password.setText("");
            password.requestFocusInWindow();
            return;
        }
        message.setText(" ");
        if (r.usingInitialPassword) {
            boolean change = UI.confirm(this, "Hi " + r.user.getName() + ", you are still using the initial password.\n"
                    + "For your security, would you like to change it now?");
            if (change) ChangePasswordDialog.open(this, r.user.getLinkedId());
        }
        dispose();
        openRoleWindow(r.user);
    }

    /** Opens only the window of the user's own role. */
    static void openRoleWindow(UserAccount u) {
        JFrame f;
        switch (u.getRole()) {
            case MANAGER: f = new ManagerFrame(); break;
            case ADMINISTRATOR: f = new AdministratorFrame(); break;
            case INSTRUCTOR:
                CancelledSessionStore.load();
                f = new InstructorFrame(DataStore.instructor(u.getLinkedId()));
                break;
            case STUDENT: f = new StudentFrame(u.getLinkedId()); break;
            case ATTENDANCE_OFFICER: f = new AttendanceOfficerFrame(); break;
            default: f = new FacilitiesOfficerFrame();
        }
        f.setVisible(true);
    }

    /** Shows the login screen (at start-up and after Logout). */
    public static void open() {
        AuthService.logout();
        new LoginFrame().setVisible(true);
    }
}
