package academy.admin;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

import academy.common.Page;
import academy.common.UI;
import academy.data.DataStore;
import academy.data.Format;
import academy.model.Student;

/** Administrator CRUD for student profiles. */
public class ManageStudentsPage implements Page {
    private final JTextField search = UI.textField(20);
    private final DefaultTableModel model = UI.model("Student ID", "Name", "Phone", "Email", "Classes");
    private final JTable table = UI.table(model);
    private final List<Student> shown = new ArrayList<>();
    private final JPanel root;

    public ManageStudentsPage() {
        UI.onChange(search, this::refresh);
        JButton view = UI.button("View", UI.Kind.SECONDARY);
        JButton add = UI.button("+ Add Student");
        JButton edit = UI.button("Update", UI.Kind.SECONDARY);
        JButton delete = UI.button("Delete", UI.Kind.DANGER);
        view.addActionListener(e -> viewSelected());
        add.addActionListener(e -> openForm(null));
        edit.addActionListener(e -> {
            Student selected = selectedStudent();
            if (selected != null) openForm(selected);
        });
        delete.addActionListener(e -> deleteSelected());

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(UI.toolbar(UI.field("Search", search), UI.field(" ", view)), BorderLayout.WEST);
        top.add(UI.toolbar(UI.field(" ", add), UI.field(" ", edit), UI.field(" ", delete)), BorderLayout.EAST);
        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setOpaque(false);
        content.add(top, BorderLayout.NORTH);
        content.add(UI.scroll(table), BorderLayout.CENTER);
        root = UI.page("Manage Students", "Add, view, search, update and delete student profiles.", content);
    }

    @Override public JComponent getComponent() { return root; }

    @Override
    public void refresh() {
        String query = search.getText().trim().toLowerCase();
        model.setRowCount(0);
        shown.clear();
        for (Student student : DataStore.students) {
            String text = (student.getId() + " " + student.getName() + " "
                    + student.getPhone() + " " + student.getEmail()).toLowerCase();
            if (!query.isEmpty() && !text.contains(query)) continue;
            shown.add(student);
            long classes = DataStore.classes.stream().filter(c -> c.isEnrolled(student.getId())).count();
            model.addRow(new Object[] { student.getId(), student.getName(),
                    Format.orDash(student.getPhone()), Format.orDash(student.getEmail()), classes });
        }
    }

    private Student selectedStudent() {
        int selected = table.getSelectedRow();
        if (selected < 0) {
            UI.error(root, "Please select a student first.");
            return null;
        }
        return shown.get(selected);
    }

    private void viewSelected() {
        Student student = selectedStudent();
        if (student == null) return;
        String classes = DataStore.classes.stream().filter(c -> c.isEnrolled(student.getId()))
                .map(c -> c.getName() + " (" + c.getId() + ")").collect(Collectors.joining(", "));
        JOptionPane.showMessageDialog(root, UI.details(
                "Student ID", student.getId(), "Name", student.getName(),
                "Phone", Format.orDash(student.getPhone()), "Email", Format.orDash(student.getEmail()),
                "Enrolled classes", Format.orDash(classes)), "Student Details", JOptionPane.INFORMATION_MESSAGE);
    }

    private void openForm(Student existing) {
        boolean editing = existing != null;
        JTextField name = UI.textField(22);
        JTextField phone = UI.textField(22);
        JTextField email = UI.textField(22);
        if (editing) {
            name.setText(existing.getName());
            phone.setText(existing.getPhone());
            email.setText(existing.getEmail());
        }

        JPanel fields = new JPanel(new GridLayout(0, 2, 8, 8));
        fields.add(new JLabel("Full name *"));
        fields.add(name);
        fields.add(new JLabel("Phone"));
        fields.add(phone);
        fields.add(new JLabel("Email"));
        fields.add(email);
        int answer = JOptionPane.showConfirmDialog(root, fields, editing ? "Update Student" : "Add Student",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (answer != JOptionPane.OK_OPTION) return;

        String fullName = name.getText().trim().replaceAll("\\s+", " ");
        String phoneValue = phone.getText().trim();
        String emailValue = email.getText().trim();
        if (fullName.isEmpty()) {
            UI.error(root, "Please enter the student's name.");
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

        if (editing) {
            existing.setName(fullName);
            existing.setPhone(phoneValue);
            existing.setEmail(emailValue);
        } else {
            String id = DataStore.nextStudentId();
            DataStore.students.add(new Student(id, fullName, phoneValue, emailValue));
        }
        DataStore.saveStudents();
        refresh();
    }

    private void deleteSelected() {
        Student student = selectedStudent();
        if (student == null) return;
        if (!UI.confirm(root, "Delete " + student.getName() + " (" + student.getId()
                + ") and all linked class, attendance, booking, payment and rating records?")) return;

        String id = student.getId();
        DataStore.students.remove(student);
        DataStore.classes.forEach(c -> c.unenrol(id));
        DataStore.bookings.removeIf(b -> b.getStudentId().equals(id));
        DataStore.attendance.removeIf(a -> a.getStudentId().equals(id));
        DataStore.payments.removeIf(p -> p.getStudentId().equals(id));
        DataStore.ratings.removeIf(r -> r.getStudentId().equals(id));
        DataStore.saveStudents();
        DataStore.saveClasses();
        DataStore.saveBookings();
        DataStore.saveAttendance();
        DataStore.savePayments();
        DataStore.saveRatings();
        refresh();
    }
}
