package academy.login;

import java.awt.*;
import java.util.Arrays;

import javax.swing.*;

import academy.common.Theme;
import academy.common.UI;

/** Lets any user change their own password (needs the current password). */
final class ChangePasswordDialog {

    private ChangePasswordDialog() { }

    /** @return true if the password was changed */
    static boolean open(Component parent, String presetUsername) {
        JTextField user = new JTextField(20);
        JPasswordField current = new JPasswordField(20), next = new JPasswordField(20), confirm = new JPasswordField(20);
        for (JComponent c : new JComponent[] { user, current, next, confirm }) {
            UI.styleInput(c);
            c.setPreferredSize(new Dimension(320, 36));
        }
        user.setText(presetUsername == null ? "" : presetUsername);

        JLabel rules = UI.subtitle("<html>At least " + AuthService.MIN_PASSWORD_LENGTH
                + " characters, with at least one letter and one number.<br>It cannot be the initial password.</html>");
        rules.setFont(Theme.font(11));
        JLabel error = new JLabel(" ");
        error.setFont(Theme.font(12));
        error.setForeground(Theme.ABSENT);

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0; g.fill = GridBagConstraints.HORIZONTAL; g.insets = new Insets(4, 0, 4, 0);
        form.add(UI.field("Username", user), g);
        form.add(UI.field("Current Password", current), g);
        form.add(UI.field("New Password", next), g);
        form.add(UI.field("Confirm New Password", confirm), g);
        form.add(rules, g);
        form.add(error, g);

        boolean[] done = new boolean[1];
        JButton cancel = UI.button("Cancel", UI.Kind.SECONDARY);
        JButton save = UI.button("Change Password");
        JDialog d = UI.dialog(parent, "Change Password", form, cancel, save);
        d.getRootPane().setDefaultButton(save);
        cancel.addActionListener(e -> d.dispose());
        save.addActionListener(e -> {
            char[] a = current.getPassword(), b = next.getPassword(), c = confirm.getPassword();
            String problem = AuthService.changePassword(user.getText(), a, b, c);
            Arrays.fill(a, '\0'); Arrays.fill(b, '\0'); Arrays.fill(c, '\0');
            if (problem != null) { error.setText(problem); return; }
            done[0] = true;
            d.dispose();
            UI.info(parent, "Your password has been changed. Please use the new password next time you log in.");
        });
        if (presetUsername != null && !presetUsername.isEmpty()) SwingUtilities.invokeLater(current::requestFocusInWindow);
        d.setVisible(true);
        return done[0];
    }
}
