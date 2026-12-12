package academy.attendance;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;

import academy.common.Page;
import academy.common.Theme;
import academy.common.UI;
import academy.data.DataStore;
import academy.data.Format;
import academy.model.AttendanceRecord;
import academy.model.ClassInfo;
import academy.model.Student;
import academy.login.AuthService;
import academy.login.Role;

/** Manage Students: add a new student, enrol them in classes, view and search students. */
public class ManageStudentsPage implements Page {

    private JPanel root;
    private final JTextField search = UI.textField(22);
    private final DefaultTableModel model = UI.model("Student ID", "Name", "Phone", "Email", "Classes Enrolled", "Attendance Rate");
    private final JTable table = UI.table(model);
    private final JLabel countLabel = UI.subtitle("");

    public ManageStudentsPage() {
        JButton add = UI.button("+ Add Student");
        JButton view = UI.button("View", UI.Kind.SECONDARY);
        JButton update = UI.button("Update", UI.Kind.SECONDARY);
        add.addActionListener(e -> openAddDialog());
        update.addActionListener(e -> openUpdateDialog());
        view.addActionListener(e -> viewSelected());
        UI.onChange(search, this::refresh);

        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { if (e.getClickCount() == 2) viewSelected(); }
        });
        UI.setColumnWidths(table, 80, 200, 120, 190, 290, 110);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(UI.toolbar(UI.field("Search", search), UI.field(" ", view)), BorderLayout.WEST);
        JPanel right = UI.toolbar(UI.field(" ", update), UI.field(" ", add));
        top.add(right, BorderLayout.EAST);

        JPanel body = new JPanel(new BorderLayout(0, 10));
        body.setOpaque(false);
        JPanel north = new JPanel(new BorderLayout(0, 8));
        north.setOpaque(false);
        north.add(top, BorderLayout.NORTH);
        north.add(countLabel, BorderLayout.SOUTH);
        body.add(north, BorderLayout.NORTH);
        body.add(UI.scroll(table), BorderLayout.CENTER);

        root = UI.page("Manage Students", "Add new students, enrol them in classes, update their details, and view or search the student list.", body);
    }

    @Override public JComponent getComponent() { return root; }

    @Override
    public void refresh() {
        String q = search.getText().trim().toLowerCase();
        model.setRowCount(0);
        int shown = 0;
        for (Student s : DataStore.students) {
            String classes = enrolledClasses(s.getId()).stream().map(ClassInfo::getName).collect(Collectors.joining(", "));
            String text = (s.getId() + " " + s.getName() + " " + s.getPhone() + " " + s.getEmail() + " " + classes).toLowerCase();
            if (!q.isEmpty() && !text.contains(q)) continue;
            model.addRow(new Object[] { s.getId(), s.getName(), Format.orDash(s.getPhone()), Format.orDash(s.getEmail()),
                    Format.orDash(classes), attendanceRate(s.getId()) });
            shown++;
        }
        countLabel.setText("Showing " + shown + " of " + DataStore.students.size() + " students");
    }

    private List<ClassInfo> enrolledClasses(String studentId) {
        return DataStore.classes.stream().filter(c -> c.isEnrolled(studentId)).collect(Collectors.toList());
    }

    private String attendanceRate(String studentId) {
        List<AttendanceRecord> recs = DataStore.attendance.stream()
                .filter(a -> a.getStudentId().equals(studentId)).collect(Collectors.toList());
        if (recs.isEmpty()) return "-";
        long attended = recs.stream().filter(a -> !a.getStatus().equals("Absent")).count();
        return Math.round(attended * 100.0 / recs.size()) + "%";
    }

    /* ---------------- Add Student ---------------- */

    private void openAddDialog() {
        String newId = DataStore.nextStudentId();
        JTextField idField = UI.textField(20);
        idField.setText(newId);
        idField.setEditable(false);
        idField.setBackground(Theme.ROW_HOVER);
        JTextField name = UI.textField(20);
        JTextField phone = UI.textField(20);
        JTextField email = UI.textField(20);

        JPanel classBox = new JPanel(new GridLayout(0, 1, 0, 4));
        classBox.setOpaque(false);
        List<JCheckBox> checks = new ArrayList<>();
        for (ClassInfo c : DataStore.classes) {
            JCheckBox cb = new JCheckBox(c.getName() + "  (" + c.getDiscipline() + ", " + c.getSchedule() + ")");
            cb.setFont(Theme.font(13));
            cb.setOpaque(false);
            cb.putClientProperty("classId", c.getId());
            checks.add(cb);
            classBox.add(cb);
        }

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(5, 0, 5, 12);
        g.weightx = 1;
        g.gridy = 0; g.gridx = 0; form.add(UI.field("Student ID (auto)", idField), g);
        g.gridx = 1; form.add(UI.field("Full Name *", name), g);
        g.gridy = 1; g.gridx = 0; form.add(UI.field("Phone Number", phone), g);
        g.gridx = 1; form.add(UI.field("Email", email), g);
        g.gridy = 2; g.gridx = 0; g.gridwidth = 2;
        form.add(UI.field("Enrol in Classes", classBox), g);
        JLabel note = UI.subtitle("<html>* required. The name is saved in capital letters.<br>"
                + "Students are also enrolled automatically when they book and pay for a class.</html>");
        g.gridy = 3; form.add(note, g);

        JButton cancel = UI.button("Cancel", UI.Kind.SECONDARY);
        JButton save = UI.button("Add Student");
        JDialog d = UI.dialog(root, "Add Student", form, cancel, save);
        cancel.addActionListener(e -> d.dispose());
        save.addActionListener(e -> {
            String n = name.getText().trim().replaceAll("\\s+", " ").toUpperCase();
            String ph = phone.getText().trim();
            String em = email.getText().trim();
            if (n.isEmpty()) { UI.error(d, "Please enter the student's name."); return; }
            if (!n.matches("[A-Z' .@/-]+")) { UI.error(d, "Name should only contain letters."); return; }
            if (!ph.isEmpty() && !ph.matches("[0-9+\\- ]{7,15}")) { UI.error(d, "Phone number is not valid (e.g. 012-3456789)."); return; }
            if (!em.isEmpty() && !em.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) { UI.error(d, "Email is not valid."); return; }
            boolean duplicate = DataStore.students.stream().anyMatch(s -> s.getName().equalsIgnoreCase(n));
            if (duplicate && !UI.confirm(d, "A student named " + n + " already exists. Add anyway?")) return;

            DataStore.students.add(new Student(newId, n, ph, em));
            for (JCheckBox cb : checks) {
                if (cb.isSelected()) DataStore.classInfo((String) cb.getClientProperty("classId")).enrol(newId);
            }
            DataStore.saveStudents();
            DataStore.saveClasses();
            d.dispose();
            refresh();
            UI.info(root, "Student " + n + " (" + newId + ") added successfully.\n\n"
                    + "Login username:  " + newId + "\n"
                    + "First password:  " + AuthService.initialPasswordOf(Role.STUDENT) + "\n\n"
                    + "The student will be asked to set a new password the first time they log in.");
        });
        d.setVisible(true);
    }

    /* ---------------- Update ---------------- */

    private void openUpdateDialog() {
        int row = table.getSelectedRow();
        if (row < 0) { UI.error(root, "Please select a student first."); return; }
        Student s = DataStore.student((String) model.getValueAt(row, 0));

        JTextField idField = UI.textField(20);
        idField.setText(s.getId());
        idField.setEditable(false);
        idField.setBackground(Theme.ROW_HOVER);
        JTextField name = UI.textField(20);
        JTextField phone = UI.textField(20);
        JTextField email = UI.textField(20);
        name.setText(s.getName());
        phone.setText(s.getPhone());
        email.setText(s.getEmail());

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(5, 0, 5, 12);
        g.weightx = 1;
        g.gridy = 0; g.gridx = 0; form.add(UI.field("Student ID", idField), g);
        g.gridx = 1; form.add(UI.field("Full Name *", name), g);
        g.gridy = 1; g.gridx = 0; form.add(UI.field("Phone Number", phone), g);
        g.gridx = 1; form.add(UI.field("Email", email), g);
        g.gridy = 2; g.gridx = 0; g.gridwidth = 2;
        form.add(UI.subtitle("* required. The name is saved in capital letters."), g);

        JButton cancel = UI.button("Cancel", UI.Kind.SECONDARY);
        JButton save = UI.button("Save Changes");
        JDialog d = UI.dialog(root, "Update Student", form, cancel, save);
        cancel.addActionListener(e -> d.dispose());
        save.addActionListener(e -> {
            String n = name.getText().trim().replaceAll("\\s+", " ").toUpperCase();
            String ph = phone.getText().trim();
            String em = email.getText().trim();
            if (n.isEmpty()) { UI.error(d, "Please enter the student's name."); return; }
            if (!n.matches("[A-Z' .@/-]+")) { UI.error(d, "Name should only contain letters."); return; }
            if (!ph.isEmpty() && !ph.matches("[0-9+\\- ]{7,15}")) { UI.error(d, "Phone number is not valid (e.g. 012-3456789)."); return; }
            if (!em.isEmpty() && !em.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) { UI.error(d, "Email is not valid."); return; }
            if (n.equals(s.getName()) && ph.equals(s.getPhone()) && em.equals(s.getEmail())) { d.dispose(); return; }

            s.setName(n);
            s.setPhone(ph);
            s.setEmail(em);
            DataStore.saveStudents();
            AuthService.renamed(s.getId(), n);   // their own password keeps working
            d.dispose();
            refresh();
            UI.info(root, "Student " + n + " (" + s.getId() + ") updated successfully.");
        });
        d.setVisible(true);
    }

    /* ---------------- View ---------------- */

    private void viewSelected() {
        int row = table.getSelectedRow();
        if (row < 0) { UI.error(root, "Please select a student first."); return; }
        Student s = DataStore.student((String) model.getValueAt(row, 0));
        List<AttendanceRecord> recs = DataStore.attendance.stream()
                .filter(a -> a.getStudentId().equals(s.getId())).collect(Collectors.toList());
        long p = recs.stream().filter(a -> a.getStatus().equals("Present")).count();
        long ab = recs.stream().filter(a -> a.getStatus().equals("Absent")).count();
        long l = recs.stream().filter(a -> a.getStatus().equals("Late")).count();
        String classes = enrolledClasses(s.getId()).stream().map(ClassInfo::getName).collect(Collectors.joining(", "));

        JPanel body = UI.details(
                "Student ID", s.getId(),
                "Name", s.getName(),
                "Phone", Format.orDash(s.getPhone()),
                "Email", Format.orDash(s.getEmail()),
                "Classes", Format.orDash(classes),
                "Present", String.valueOf(p),
                "Absent", String.valueOf(ab),
                "Late", String.valueOf(l),
                "Attendance Rate", attendanceRate(s.getId()));
        JButton close = UI.button("Close", UI.Kind.SECONDARY);
        JDialog d = UI.dialog(root, "Student Details", body, close);
        close.addActionListener(e -> d.dispose());
        d.setVisible(true);
    }
}
