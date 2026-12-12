package academy.login;

import java.awt.*;
import java.io.File;
import java.io.IOException;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;

import academy.common.ProfilePictures;
import academy.common.Theme;
import academy.common.UI;

/**
 * Profile window opened by the Profile button of every role:
 * shows the logged-in user's picture and details, lets them upload / remove a profile picture
 * and change their password. "More Details" shows the role's own extra information.
 */
public final class ProfileDialog {

    private ProfileDialog() { }

    /**
     * @param roleName    shown when nobody is logged in
     * @param moreDetails the role's own profile information (may be null)
     * @param onChanged   called after the picture changes, so the window header can update
     */
    public static void open(Component parent, String roleName, Runnable moreDetails, Runnable onChanged) {
        UserAccount user = AuthService.currentUser();

        JLabel picture = new JLabel();
        picture.setHorizontalAlignment(SwingConstants.CENTER);
        Runnable paintPicture = () -> picture.setIcon(user == null
                ? ProfilePictures.avatar(null, roleName, 120)
                : ProfilePictures.avatar(user.getUsername(), user.getName(), 120));
        paintPicture.run();

        JButton upload = UI.button("Upload Photo", UI.Kind.OUTLINE);
        JButton remove = UI.button("Remove Photo", UI.Kind.SECONDARY);
        remove.setEnabled(user != null && ProfilePictures.has(user.getUsername()));
        upload.setEnabled(user != null);

        JLabel note = UI.subtitle("<html><div style='text-align:center;width:150px'>JPG, PNG, GIF or BMP, max 5 MB. "
                + "The photo is cropped to a square.</div></html>");
        note.setFont(Theme.font(10));
        note.setHorizontalAlignment(SwingConstants.CENTER);

        JPanel left = new JPanel(new GridBagLayout());
        left.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0; g.insets = new Insets(0, 0, 10, 0); g.fill = GridBagConstraints.HORIZONTAL;
        left.add(picture, g);
        left.add(upload, g);
        left.add(remove, g);
        left.add(note, g);

        JPanel info;
        if (user == null) {
            info = UI.details("Role", roleName, "Status", "Not logged in");
        } else {
            info = UI.details(
                    "Name", user.getName(),
                    "Role", user.getRole().getDisplayName(),
                    "ID", user.getLinkedId(),
                    "Login username", user.getRole() == Role.MANAGER ? "manager"
                            : user.getRole() == Role.ADMINISTRATOR ? usernameOfAdmin(user) : user.getLinkedId(),
                    "Password", AuthService.isUsingInitialPassword(user) ? "Initial password - please change it" : "Changed by you");
        }
        JLabel title = new JLabel(user == null ? roleName : user.getName());
        title.setFont(Theme.bold(18));
        title.setForeground(Theme.DARKER_BLUE);

        JButton changePw = UI.button("Change Password");
        changePw.setEnabled(user != null);
        JButton more = UI.button("More Details", UI.Kind.SECONDARY);
        more.setEnabled(moreDetails != null);

        JPanel right = new JPanel(new BorderLayout(0, 14));
        right.setOpaque(false);
        right.add(title, BorderLayout.NORTH);
        right.add(info, BorderLayout.CENTER);
        right.add(UI.toolbar(changePw, more), BorderLayout.SOUTH);
        ((FlowLayout) ((JPanel) right.getComponent(2)).getLayout()).setHgap(10);

        JPanel body = new JPanel(new BorderLayout(24, 0));
        body.add(left, BorderLayout.WEST);
        body.add(right, BorderLayout.CENTER);
        body.setBorder(new EmptyBorder(6, 6, 6, 6));

        JButton close = UI.button("Close", UI.Kind.SECONDARY);
        JDialog d = UI.dialog(parent, "My Profile", body, close);
        close.addActionListener(e -> d.dispose());

        upload.addActionListener(e -> {
            JFileChooser fc = new JFileChooser();
            fc.setDialogTitle("Choose a profile picture");
            fc.setFileFilter(new FileNameExtensionFilter("Pictures (JPG, PNG, GIF, BMP)", ProfilePictures.TYPES));
            fc.setAcceptAllFileFilterUsed(false);
            if (fc.showOpenDialog(d) != JFileChooser.APPROVE_OPTION) return;
            File f = fc.getSelectedFile();
            String problem = ProfilePictures.validate(f);
            if (problem != null) { UI.error(d, problem); return; }
            try {
                ProfilePictures.save(user.getUsername(), f);
            } catch (IOException ex) {
                UI.error(d, "Could not save the picture: " + ex.getMessage());
                return;
            }
            paintPicture.run();
            remove.setEnabled(true);
            if (onChanged != null) onChanged.run();
        });
        remove.addActionListener(e -> {
            if (!UI.confirm(d, "Remove your profile picture?")) return;
            ProfilePictures.delete(user.getUsername());
            paintPicture.run();
            remove.setEnabled(false);
            if (onChanged != null) onChanged.run();
        });
        changePw.addActionListener(e -> ChangePasswordDialog.open(d, user.getLinkedId()));
        more.addActionListener(e -> moreDetails.run());

        d.pack();
        d.setLocationRelativeTo(parent);
        d.setVisible(true);
    }

    private static String usernameOfAdmin(UserAccount user) {
        for (academy.model.Administrator a : academy.data.DataStore.administrators)
            if (a.getId().equals(user.getLinkedId())) return a.getUsername() + "  (or " + a.getId() + ")";
        return user.getLinkedId();
    }
}
