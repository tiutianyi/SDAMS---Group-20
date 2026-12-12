package academy.manager;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.swing.JComponent;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

import academy.common.Page;
import academy.common.Theme;
import academy.common.UI;
import academy.data.DataStore;
import academy.model.Administrator;
import academy.model.Instructor;

/** Searchable staff directory and distribution by role. */
public final class StaffReportPage implements Page {
    private static final List<String> ROLES = Arrays.asList(
            "Administrator", "Instructor", "Facilities Officer", "Attendance Officer");

    private JPanel root;
    private final JTextField search = UI.textField(18);
    private final JComboBox<String> role = UI.combo();
    private final JLabel totalStaff;
    private final JLabel totalRoles;
    private final JPanel distribution = new JPanel(new GridBagLayout());
    private final DefaultTableModel model = UI.model("Staff ID", "Name", "Username", "Role");
    private final javax.swing.JTable table = UI.table(model);
    private List<StaffMember> staff = new ArrayList<>();

    public StaffReportPage() {
        JPanel summaryCards = UI.cardRow(2);
        totalStaff = UI.statCard(summaryCards, "Total Staff", Theme.MAIN_BLUE);
        totalRoles = UI.statCard(summaryCards, "Staff Roles", Theme.DARKER_MAIN_BLUE);
        distribution.setOpaque(false);

        UI.fillCombo(role, "All Roles", ROLES);
        UI.onChange(search, this::applyFilters);
        UI.onSelect(role, this::applyFilters);

        JPanel filters = UI.toolbar(UI.field("Search by name, ID or username", search),
                UI.field("Role", role));
        JPanel directory = new JPanel(new BorderLayout(0, 10));
        directory.setOpaque(false);
        directory.add(filters, BorderLayout.NORTH);
        directory.add(UI.scroll(table), BorderLayout.CENTER);

        JPanel report = new JPanel(new BorderLayout(0, 16));
        report.setOpaque(false);
        report.add(summaryCards, BorderLayout.NORTH);
        report.add(UI.section("Staff Distribution", distribution), BorderLayout.CENTER);

        JPanel content = new JPanel(new BorderLayout(0, 16));
        content.setOpaque(false);
        content.add(report, BorderLayout.NORTH);
        content.add(directory, BorderLayout.CENTER);
        root = UI.page("Staff Report",
                "View staff by role and search by name, ID or username.", content);
        role.setPreferredSize(new Dimension(200, 34));
    }

    @Override public JComponent getComponent() { return root; }

    @Override
    public void refresh() {
        staff = new ArrayList<>();
        for (Administrator administrator : DataStore.administrators) {
            staff.add(new StaffMember(administrator.getId(), administrator.getName(),
                    administrator.getUsername(), "Administrator"));
        }
        for (Instructor instructor : DataStore.instructors) {
            staff.add(new StaffMember(instructor.getId(), instructor.getName(), instructor.getId(), "Instructor"));   // login username = ID
        }
        for (academy.model.StaffMember member : DataStore.staff) {
            String role = roleName(member.getRoleCode(), member.getDetail());
            staff.add(new StaffMember(member.getId(), member.getName(), member.getId(), role));   // login username = ID
        }
        totalStaff.setText(String.valueOf(staff.size()));
        totalRoles.setText(String.valueOf(ROLES.size()));
        updateDistribution();
        applyFilters();
    }

    private void updateDistribution() {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String item : ROLES) counts.put(item, 0);
        for (StaffMember member : staff) {
            Integer count = counts.get(member.role);
            if (count != null) counts.put(member.role, count + 1);
        }
        int max = 1;
        for (int count : counts.values()) max = Math.max(max, count);

        distribution.removeAll();
        int row = 0;
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            JLabel name = new JLabel(entry.getKey());
            name.setFont(Theme.font(12));
            name.setForeground(Theme.GRAY);
            JProgressBar bar = new JProgressBar(0, max);
            bar.setValue(entry.getValue());
            bar.setStringPainted(false);
            bar.setBorderPainted(false);
            bar.setBackground(Theme.LIGHT_BLUE);
            bar.setForeground(roleColor(entry.getKey()));
            JLabel value = new JLabel(String.valueOf(entry.getValue()));
            value.setFont(Theme.bold(12));
            value.setForeground(Theme.GRAY);

            GridBagConstraints g = new GridBagConstraints();
            g.gridy = row++;
            g.insets = new Insets(6, 8, 6, 8);
            g.gridx = 0;
            g.weightx = 0;
            g.fill = GridBagConstraints.HORIZONTAL;
            g.anchor = GridBagConstraints.WEST;
            distribution.add(name, g);
            g.gridx = 1;
            g.weightx = 1;
            distribution.add(bar, g);
            g.gridx = 2;
            g.weightx = 0;
            distribution.add(value, g);
        }
        distribution.revalidate();
        distribution.repaint();
    }

    private Color roleColor(String roleName) {
        switch (roleName) {
            case "Administrator": return Theme.DARKER_MAIN_BLUE;
            case "Instructor": return Theme.MAIN_BLUE;
            case "Facilities Officer": return Theme.LATE;
            default: return Theme.PRESENT;
        }
    }

    private static String roleName(String roleCode, String detail) {
        if ("I".equalsIgnoreCase(roleCode)) return "Instructor";
        if ("F".equalsIgnoreCase(roleCode)) return "Facilities Officer";
        if ("O".equalsIgnoreCase(roleCode)) return "Attendance Officer";

        String normalized = detail == null ? "" : detail.trim().toLowerCase(Locale.ROOT);
        if (normalized.contains("facilities")) return "Facilities Officer";
        if (normalized.contains("attendance")) return "Attendance Officer";
        return "Other";
    }

    private void applyFilters() {
        String query = search.getText().trim().toLowerCase(Locale.ROOT);
        String selectedRole = (String) role.getSelectedItem();
        model.setRowCount(0);
        for (StaffMember member : staff) {
            if (selectedRole != null && !"All Roles".equals(selectedRole) && !selectedRole.equals(member.role)) continue;
            String text = (member.id + " " + member.name + " " + member.username + " " + member.role)
                    .toLowerCase(Locale.ROOT);
            if (!query.isEmpty() && !text.contains(query)) continue;
            model.addRow(new Object[] { member.id, member.name, member.username, member.role });
        }
    }

    private static final class StaffMember {
        private final String id;
        private final String name;
        private final String username;
        private final String role;

        private StaffMember(String id, String name, String username, String role) {
            this.id = id;
            this.name = name;
            this.username = username == null || username.trim().isEmpty() ? "-" : username;
            this.role = role;
        }
    }
}
