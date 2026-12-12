package academy.admin;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import javax.swing.JTable;

import academy.common.Page;
import academy.common.UI;
import academy.data.DataStore;
import academy.data.Format;
import academy.login.AuthService;
import academy.login.Role;
import academy.model.Instructor;
import academy.model.StaffMember;

/** Administrator CRUD for instructors and facilities/attendance officers. */
public class ManageStaffPage implements Page {
    private static final String[] ROLES = {
            "I - Instructor", "F - Facilities Officer", "O - Attendance Officer"
    };

    private final JTextField search = UI.textField(18);
    private final JComboBox<String> roleFilter = UI.combo();
    private final DefaultTableModel model = UI.model("Staff ID", "Name", "Role", "Phone", "Email", "Detail");
    private final JTable table = UI.table(model);
    private final List<StaffRow> shown = new ArrayList<>();
    private final JPanel root;

    public ManageStaffPage() {
        roleFilter.addItem("All Roles");
        for (String role : ROLES) roleFilter.addItem(role);
        UI.onChange(search, this::refresh);
        UI.onSelect(roleFilter, this::refresh);

        JButton view = UI.button("View", UI.Kind.SECONDARY);
        JButton add = UI.button("+ Add Staff");
        JButton edit = UI.button("Update", UI.Kind.SECONDARY);
        JButton delete = UI.button("Delete", UI.Kind.DANGER);
        JButton reset = UI.button("Reset Password", UI.Kind.SECONDARY);
        view.addActionListener(e -> viewSelected());
        reset.addActionListener(e -> resetPassword());
        add.addActionListener(e -> openForm(null));
        edit.addActionListener(e -> {
            StaffRow selected = selectedRow();
            if (selected != null) openForm(selected);
        });
        delete.addActionListener(e -> deleteSelected());

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(UI.toolbar(UI.field("Search", search), UI.field("Role", roleFilter), UI.field(" ", view)),
                BorderLayout.WEST);
        top.add(UI.toolbar(UI.field(" ", add), UI.field(" ", edit), UI.field(" ", reset), UI.field(" ", delete)),
                BorderLayout.EAST);

        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setOpaque(false);
        content.add(top, BorderLayout.NORTH);
        content.add(UI.scroll(table), BorderLayout.CENTER);
        root = UI.page("Manage Staff",
                "Add, view, search, update and delete instructors and officers, and reset forgotten passwords.", content);
    }

    @Override public JComponent getComponent() { return root; }

    @Override
    public void refresh() {
        String query = search.getText().trim().toLowerCase();
        String role = selectedRoleCode();
        model.setRowCount(0);
        shown.clear();
        for (Instructor instructor : DataStore.instructors) {
            addIfMatching(new StaffRow(instructor), query, role);
        }
        for (StaffMember member : DataStore.staff) {
            addIfMatching(new StaffRow(member), query, role);
        }
    }

    private void addIfMatching(StaffRow row, String query, String role) {
        String text = (row.id + " " + row.name + " " + roleName(row.roleCode) + " "
                + row.phone + " " + row.email + " " + row.detail).toLowerCase();
        if (!role.isEmpty() && !role.equals(row.roleCode)) return;
        if (!query.isEmpty() && !text.contains(query)) return;
        shown.add(row);
        model.addRow(new Object[] { row.id, row.name, roleName(row.roleCode),
                Format.orDash(row.phone), Format.orDash(row.email), Format.orDash(row.detail) });
    }

    private String selectedRoleCode() {
        Object selected = roleFilter.getSelectedItem();
        return selected == null || selected.toString().startsWith("All") ? "" : selected.toString().substring(0, 1);
    }

    private StaffRow selectedRow() {
        int selected = table.getSelectedRow();
        if (selected < 0) {
            UI.error(root, "Please select a staff member first.");
            return null;
        }
        return shown.get(selected);
    }

    private void viewSelected() {
        StaffRow row = selectedRow();
        if (row == null) return;
        String detailLabel = detailLabelFor(row.roleCode);
        JOptionPane.showMessageDialog(root, UI.details(
                "Staff ID", row.id, "Name", row.name, "Role", roleName(row.roleCode),
                "Phone", Format.orDash(row.phone), "Email", Format.orDash(row.email),
                detailLabel, Format.orDash(row.detail)), "Staff Details", JOptionPane.INFORMATION_MESSAGE);
    }

    private void openForm(StaffRow existing) {
        boolean editing = existing != null;
        JComboBox<String> role = UI.combo();
        for (String r : ROLES) role.addItem(r);
        JLabel detailLabel = new JLabel();
        JTextField name = UI.textField(22);
        JTextField phone = UI.textField(22);
        JTextField email = UI.textField(22);
        JTextField detail = UI.textField(22);
        if (editing) {
            role.setSelectedIndex(roleIndex(existing.roleCode));
            role.setEnabled(false);
            name.setText(existing.name);
            phone.setText(existing.phone);
            email.setText(existing.email);
            detail.setText(existing.detail);
        }
        Runnable updateDetailLabel = () -> detailLabel.setText(detailLabelFor(
                role.getSelectedItem().toString().substring(0, 1)));
        updateDetailLabel.run();
        role.addActionListener(e -> updateDetailLabel.run());

        JPanel fields = new JPanel(new GridLayout(0, 2, 8, 8));
        fields.add(new JLabel("Role"));
        fields.add(role);
        fields.add(new JLabel("Full name *"));
        fields.add(name);
        fields.add(new JLabel("Phone"));
        fields.add(phone);
        fields.add(new JLabel("Email"));
        fields.add(email);
        fields.add(detailLabel);
        fields.add(detail);
        int answer = JOptionPane.showConfirmDialog(root, fields, editing ? "Update Staff" : "Add Staff",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (answer != JOptionPane.OK_OPTION) return;

        String fullName = name.getText().trim().replaceAll("\\s+", " ");
        String phoneValue = phone.getText().trim();
        String emailValue = email.getText().trim();
        String detailValue = detail.getText().trim();
        if (fullName.isEmpty()) {
            UI.error(root, "Please enter the staff member's name.");
            return;
        }
        if (!phoneValue.isEmpty() && !phoneValue.matches("[0-9+\\- ]{7,15}")) {
            UI.error(root, "Enter a valid phone number (7 to 15 digits, spaces or hyphens).");
            return;
        }
        if (!emailValue.isEmpty() && !emailValue.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            UI.error(root, "Enter a valid email address.");
            return;
        }

        String newId = null;
        String newRole = null;
        if (editing) {
            existing.update(fullName, phoneValue, emailValue, detailValue);
            AuthService.renamed(existing.id, fullName);   // their own password keeps working
        } else {
            String roleCode = role.getSelectedItem().toString().substring(0, 1);
            String id = DataStore.nextId(existingIds(roleCode), roleCode, 3);
            newId = id;
            newRole = roleCode;
            if (roleCode.equals("I")) {
                DataStore.instructors.add(new Instructor(id, fullName, detailValue, phoneValue, emailValue));
                DataStore.saveInstructors();
            } else {
                DataStore.staff.add(new StaffMember(id, roleCode, fullName, emailValue, phoneValue, detailValue));
                DataStore.saveStaff();
            }
        }
        if (editing) save(existing);
        refresh();
        if (editing) {
            UI.info(root, fullName + " (" + existing.id + ") has been updated.");
        } else {
            UI.info(root, roleName(newRole) + " " + fullName + " has been added.\n\n"
                    + "Login username:  " + newId + "\n"
                    + "First password:  " + AuthService.initialPasswordOf(loginRole(newRole)) + "\n\n"
                    + "They will be asked to set a new password the first time they log in.");
        }
    }

    private void resetPassword() {
        StaffRow row = selectedRow();
        if (row == null) return;
        if (!UI.confirm(root, "Reset the password of " + row.name + " (" + row.id + ")?\n\n"
                + "Use this when the staff member forgot their password.")) return;
        String password = AuthService.resetPassword(row.id);
        if (password == null) {
            UI.error(root, "This staff member's login account could not be found.");
            return;
        }
        UI.info(root, "Password reset for " + row.name + ".\n\n"
                + "Login username:  " + row.id + "\n"
                + "Password:  " + password + "\n\n"
                + "They will be asked to set a new password when they log in.");
    }

    private static String detailLabelFor(String code) {
        return code.equals("I") ? "Speciality" : "Department / Detail";
    }

    private static Role loginRole(String code) {
        switch (code) {
            case "I": return Role.INSTRUCTOR;
            case "F": return Role.FACILITIES_OFFICER;
            default: return Role.ATTENDANCE_OFFICER;
        }
    }

    private List<String> existingIds(String roleCode) {
        if (roleCode.equals("I")) {
            return DataStore.instructors.stream().map(Instructor::getId).collect(Collectors.toList());
        }
        return DataStore.staff.stream().filter(s -> s.getRoleCode().equals(roleCode))
                .map(StaffMember::getId).collect(Collectors.toList());
    }

    private void save(StaffRow row) {
        if (row.instructor != null) DataStore.saveInstructors();
        else DataStore.saveStaff();
    }

    private void deleteSelected() {
        StaffRow row = selectedRow();
        if (row == null) return;
        if (row.instructor != null && (DataStore.classes.stream()
                .anyMatch(c -> c.getInstructorId().equals(row.id))
                || DataStore.ratings.stream().anyMatch(r -> r.getInstructorId().equals(row.id)))) {
            UI.error(root, "This instructor has linked classes or ratings. Reassign or remove those records before deleting.");
            return;
        }
        if (!UI.confirm(root, "Delete " + row.name + " (" + row.id + ")?")) return;
        if (row.instructor != null) {
            DataStore.instructors.remove(row.instructor);
            DataStore.saveInstructors();
        } else {
            DataStore.staff.remove(row.member);
            DataStore.saveStaff();
        }
        AuthService.forget(row.id);   // password and profile picture are removed
        refresh();
        UI.info(root, row.name + " (" + row.id + ") has been deleted.");
    }

    private int roleIndex(String code) {
        switch (code) {
            case "F": return 1;
            case "O": return 2;
            default: return 0;
        }
    }

    private String roleName(String code) {
        switch (code) {
            case "I": return "Instructor";
            case "F": return "Facilities Officer";
            case "O": return "Attendance Officer";
            default: return code;
        }
    }

    private static final class StaffRow {
        private final String id;
        private final String roleCode;
        private final Instructor instructor;
        private final StaffMember member;
        private final String name;
        private final String phone;
        private final String email;
        private final String detail;

        private StaffRow(Instructor instructor) {
            this.id = instructor.getId();
            this.roleCode = "I";
            this.instructor = instructor;
            this.member = null;
            this.name = instructor.getName();
            this.phone = instructor.getPhone();
            this.email = instructor.getEmail();
            this.detail = instructor.getSpeciality();
        }

        private StaffRow(StaffMember member) {
            this.id = member.getId();
            this.roleCode = member.getRoleCode();
            this.instructor = null;
            this.member = member;
            this.name = member.getName();
            this.phone = member.getPhone();
            this.email = member.getEmail();
            this.detail = member.getDetail();
        }

        private void update(String name, String phone, String email, String detail) {
            if (instructor != null) {
                instructor.setName(name);
                instructor.setPhone(phone);
                instructor.setEmail(email);
                instructor.setSpeciality(detail);
            } else {
                member.setName(name);
                member.setPhone(phone);
                member.setEmail(email);
                member.setDetail(detail);
            }
        }
    }
}
