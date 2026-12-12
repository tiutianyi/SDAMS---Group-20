package academy.manager;

import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Comparator;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

import academy.common.Page;
import academy.common.Theme;
import academy.common.UI;
import academy.data.DataStore;
import academy.model.Administrator;

/** Add, view, search, update and delete administrator records. */
public final class ManageAdministratorsPage implements Page {
    private JPanel root;
    private final JTextField search = UI.textField(20);
    private final JLabel count = UI.subtitle("");
    private final DefaultTableModel model = UI.model("Administrator ID", "Name", "Username");
    private final javax.swing.JTable table = UI.table(model);

    public ManageAdministratorsPage() {
        JButton add = UI.button("+ Add Administrator");
        JButton view = UI.button("View", UI.Kind.SECONDARY);
        JButton edit = UI.button("Edit", UI.Kind.SECONDARY);
        JButton delete = UI.button("Delete", UI.Kind.DANGER);
        JButton reset = UI.button("Reset Password", UI.Kind.OUTLINE);
        reset.addActionListener(e -> resetSelected());
        add.addActionListener(e -> openEditor(null));
        view.addActionListener(e -> viewSelected());
        edit.addActionListener(e -> editSelected());
        delete.addActionListener(e -> deleteSelected());
        UI.onChange(search, this::refresh);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(UI.toolbar(UI.field("Search by name, ID or username", search), UI.field(" ", view),
                UI.field(" ", edit), UI.field(" ", reset), UI.field(" ", delete)), BorderLayout.WEST);
        top.add(UI.toolbar(UI.field(" ", add)), BorderLayout.EAST);

        JPanel body = new JPanel(new BorderLayout(0, 10));
        body.setOpaque(false);
        JPanel north = new JPanel(new BorderLayout(0, 8));
        north.setOpaque(false);
        north.add(top, BorderLayout.NORTH);
        north.add(count, BorderLayout.SOUTH);
        body.add(north, BorderLayout.NORTH);
        body.add(UI.scroll(table), BorderLayout.CENTER);

        root = UI.page("Manage Administrators",
                "Create, view, search, update and delete administrator accounts.", body);
    }

    @Override public JComponent getComponent() { return root; }

    @Override
    public void refresh() {
        String query = search.getText().trim().toLowerCase(Locale.ROOT);
        List<Administrator> all = new ArrayList<>(DataStore.administrators);
        all.sort(Comparator.comparing(Administrator::getName, String.CASE_INSENSITIVE_ORDER));
        model.setRowCount(0);
        int shown = 0;
        for (Administrator administrator : all) {
            String text = (administrator.getId() + " " + administrator.getName() + " "
                    + administrator.getUsername()).toLowerCase(Locale.ROOT);
            if (!query.isEmpty() && !text.contains(query)) continue;
            model.addRow(new Object[] { administrator.getId(), administrator.getName(), administrator.getUsername() });
            shown++;
        }
        count.setText("Showing " + shown + " of " + all.size() + " administrators");
    }

    private void viewSelected() {
        Administrator administrator = findSelected();
        if (administrator == null) return;
        JPanel details = UI.details("Administrator ID", administrator.getId(),
                "Name", administrator.getName(), "Username", administrator.getUsername());
        JButton close = UI.button("Close", UI.Kind.SECONDARY);
        JDialog dialog = UI.dialog(root, "Administrator Details", details, close);
        close.addActionListener(e -> dialog.dispose());
        dialog.setVisible(true);
    }

    private void editSelected() {
        Administrator administrator = findSelected();
        if (administrator != null) openEditor(administrator);
    }

    private void deleteSelected() {
        Administrator administrator = findSelected();
        if (administrator == null) return;
        if (!UI.confirm(root, "Delete administrator " + administrator.getName() + " (" + administrator.getId() + ")?")) return;
        try {
            DataStore.deleteAdministrator(administrator.getId());
            academy.login.AuthService.forget(administrator.getId());   // the deleted admin's password is removed
            refresh();
            UI.info(root, "Administrator " + administrator.getName() + " was deleted and can no longer log in.");
        } catch (IllegalArgumentException ex) {
            UI.error(root, "Could not delete administrator: " + ex.getMessage());
        }
    }

    /** Sets the selected administrator's password back to the initial password (forgot password). */
    private void resetSelected() {
        Administrator administrator = findSelected();
        if (administrator == null) return;
        if (!UI.confirm(root, "Reset the password of " + administrator.getName() + " (" + administrator.getId() + ")?\n"
                + "Their password will go back to the initial administrator password.")) return;
        String initial = academy.login.AuthService.resetPassword(administrator.getId());
        if (initial == null) { UI.error(root, "Could not reset the password."); return; }
        UI.info(root, "Password reset. " + administrator.getName() + " can now log in with username \""
                + administrator.getUsername() + "\" and password " + initial + ",\nthen change it with Change Password.");
    }

    private Administrator findSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UI.error(root, "Please select an administrator first.");
            return null;
        }
        String id = String.valueOf(model.getValueAt(row, 0));
        for (Administrator administrator : DataStore.administrators) {
            if (administrator.getId().equals(id)) return administrator;
        }
        return null;
    }

    private void openEditor(Administrator existing) {
        String id = existing == null ? DataStore.nextAdministratorId() : existing.getId();

        JTextField idField = UI.textField(20);
        idField.setText(id);
        idField.setEditable(false);
        idField.setBackground(Theme.ROW_HOVER);
        JTextField name = UI.textField(20);
        JTextField username = UI.textField(20);
        if (existing != null) {
            name.setText(existing.getName());
            username.setText(existing.getUsername());
        }

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;
        g.insets = new Insets(5, 0, 5, 12);
        g.gridx = 0;
        g.gridy = 0;
        form.add(UI.field("Administrator ID", idField), g);
        g.gridx = 1;
        form.add(UI.field("Full Name *", name), g);
        g.gridx = 0;
        g.gridy = 1;
        form.add(UI.field("Username *", username), g);
        g.gridx = 1;
        form.add(new JLabel(" * Required fields"), g);

        JButton cancel = UI.button("Cancel", UI.Kind.SECONDARY);
        JButton save = UI.button(existing == null ? "Add Administrator" : "Save Changes");
        JDialog dialog = UI.dialog(root, existing == null ? "Add Administrator" : "Update Administrator",
                form, cancel, save);
        cancel.addActionListener(e -> dialog.dispose());
        save.addActionListener(e -> {
            String cleanName = name.getText().trim().replaceAll("\\s+", " ");
            String cleanUsername = username.getText().trim();
            if (cleanName.isEmpty() || !cleanName.matches("[\\p{L}][\\p{L} .'-]*")) {
                UI.error(dialog, "Enter a valid administrator name.");
                return;
            }
            if (!cleanUsername.matches("[A-Za-z0-9._-]{3,30}")) {
                UI.error(dialog, "Username must be 3-30 characters and use letters, numbers, '.', '_' or '-'.");
                return;
            }
            if (academy.login.AuthService.isReservedUsername(cleanUsername)) {
                UI.error(dialog, "\"" + cleanUsername + "\" cannot be used as a username, because it would clash with\n"
                        + "another login (\"manager\" or an ID such as S001, I001, O001, F001, ADM001).\n"
                        + "Please choose a username like firstname.lastname.");
                return;
            }
            try {
                for (Administrator current : DataStore.administrators) {
                    if (!current.getId().equals(id) && current.getUsername().equalsIgnoreCase(cleanUsername)) {
                        UI.error(dialog, "That username is already in use.");
                        return;
                    }
                }
                Administrator updated = new Administrator(id, cleanName, cleanUsername);
                if (existing == null) DataStore.addAdministrator(updated);
                else {
                    DataStore.updateAdministrator(updated);
                    academy.login.AuthService.renamed(id, cleanName);   // keep their own password after a name change
                }
                dialog.dispose();
                refresh();
                UI.info(root, existing == null
                        ? "Administrator " + cleanName + " (" + id + ") added.\nThey can log in with username \"" + cleanUsername
                          + "\" and the initial password " + academy.login.AuthService.initialPasswordOf(academy.login.Role.ADMINISTRATOR) + "."
                        : "Administrator " + cleanName + " (" + id + ") updated.");
            } catch (IllegalArgumentException ex) {
                UI.error(dialog, "Could not save administrator: " + ex.getMessage());
            }
        });
        dialog.setVisible(true);
    }
}
