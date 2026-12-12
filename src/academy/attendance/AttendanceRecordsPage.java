package academy.attendance;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;

import academy.common.Page;
import academy.common.UI;
import academy.data.DataStore;
import academy.data.Format;
import academy.model.*;

/** Attendance Records: View, Search, Filter by Student / Class / Instructor / Discipline / Date. */
public class AttendanceRecordsPage implements Page {

    private static final String ALL_STUDENTS = "All Students", ALL_CLASSES = "All Classes",
            ALL_INSTRUCTORS = "All Instructors", ALL_DISCIPLINES = "All Disciplines", ALL_DATES = "All Dates",
            ALL_STATUSES = "All Statuses";

    private JPanel root;
    private final JTextField search = UI.textField(18);
    private final JComboBox<Object> fStudent = UI.combo(), fClass = UI.combo(), fInstructor = UI.combo(),
            fDiscipline = UI.combo(), fDate = UI.combo(), fStatus = UI.combo();
    private final DefaultTableModel model = UI.model("Record ID", "Date", "Student", "Class", "Discipline", "Instructor", "Status");
    private final JTable table = UI.table(model);
    private final JLabel countLabel = UI.subtitle("");
    private final List<AttendanceRecord> shown = new ArrayList<>();
    private boolean loading;

    public AttendanceRecordsPage() {
        fStatus.addItem(ALL_STATUSES);
        for (String st : AttendanceRecord.STATUSES) fStatus.addItem(st);
        for (JComboBox<Object> c : List.of(fStudent, fClass, fInstructor, fDiscipline, fDate, fStatus)) {
            c.setPreferredSize(new Dimension(c == fStatus ? 130 : 150, 34));
            UI.onSelect(c, () -> { if (!loading) applyFilters(); });
        }
        UI.onChange(search, this::applyFilters);

        JButton clear = UI.button("Clear", UI.Kind.SECONDARY);
        JButton view = UI.button("View", UI.Kind.OUTLINE);
        clear.addActionListener(e -> {
            loading = true;
            search.setText("");
            for (JComboBox<Object> c : List.of(fStudent, fClass, fInstructor, fDiscipline, fDate, fStatus)) c.setSelectedIndex(0);
            loading = false;
            applyFilters();
        });
        view.addActionListener(e -> viewSelected());
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { if (e.getClickCount() == 2) viewSelected(); }
        });
        table.getColumnModel().getColumn(6).setCellRenderer(new UI.BadgeRenderer());

        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        row1.setOpaque(false);
        row1.add(UI.field("Search", search));
        row1.add(UI.field("Student", fStudent));
        row1.add(UI.field("Class", fClass));
        row1.add(UI.field("Instructor", fInstructor));
        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        row2.setOpaque(false);
        row2.add(UI.field("Discipline", fDiscipline));
        row2.add(UI.field("Date", fDate));
        row2.add(UI.field("Status", fStatus));
        row2.add(UI.field(" ", clear));
        row2.add(UI.field(" ", view));
        JPanel filters = new JPanel(new GridLayout(2, 1, 0, 0));
        filters.setOpaque(false);
        filters.add(row1);
        filters.add(row2);

        JPanel north = new JPanel(new BorderLayout(0, 6));
        north.setOpaque(false);
        north.add(filters, BorderLayout.NORTH);
        north.add(countLabel, BorderLayout.SOUTH);

        JPanel body = new JPanel(new BorderLayout(0, 10));
        body.setOpaque(false);
        body.add(north, BorderLayout.NORTH);
        body.add(UI.scroll(table), BorderLayout.CENTER);

        root = UI.page("Attendance Records", "View, search and filter every attendance record by student, class, instructor, discipline, date or status.", body);
    }

    @Override public JComponent getComponent() { return root; }

    /** Refill the filter lists (keeps the current choice) so new students / dates appear. */
    private void reloadFilters() {
        loading = true;
        refill(fStudent, ALL_STUDENTS, new ArrayList<>(DataStore.students));
        refill(fClass, ALL_CLASSES, new ArrayList<>(DataStore.classes));
        refill(fInstructor, ALL_INSTRUCTORS, new ArrayList<>(DataStore.instructors));
        refill(fDiscipline, ALL_DISCIPLINES, new ArrayList<>(DataStore.disciplines()));
        List<Object> dates = DataStore.attendance.stream().map(AttendanceRecord::getDate).distinct()
                .sorted(Comparator.reverseOrder()).map(Format::date).collect(Collectors.toList());
        refill(fDate, ALL_DATES, dates);
        loading = false;
    }

    private void refill(JComboBox<Object> c, String all, List<Object> items) {
        Object keep = c.getSelectedItem();
        c.removeAllItems();
        c.addItem(all);
        for (Object o : items) c.addItem(o);
        if (keep != null) {
            for (int i = 0; i < c.getItemCount(); i++) if (c.getItemAt(i).toString().equals(keep.toString())) c.setSelectedIndex(i);
        }
    }

    /** Called each time the page opens. */
    @Override
    public void refresh() {
        reloadFilters();
        applyFilters();
    }

    private void applyFilters() {
        String q = search.getText().trim().toLowerCase();
        Object st = fStudent.getSelectedItem(), cl = fClass.getSelectedItem(), in = fInstructor.getSelectedItem(),
                di = fDiscipline.getSelectedItem(), dt = fDate.getSelectedItem(), ss = fStatus.getSelectedItem();

        List<AttendanceRecord> rows = DataStore.attendance.stream().filter(a -> {
            ClassInfo c = DataStore.classInfo(a.getClassId());
            Student s = DataStore.student(a.getStudentId());
            if (st instanceof Student && !((Student) st).getId().equals(a.getStudentId())) return false;
            if (cl instanceof ClassInfo && !((ClassInfo) cl).getId().equals(a.getClassId())) return false;
            if (in instanceof Instructor && !((Instructor) in).getId().equals(c.getInstructorId())) return false;
            if (di != null && !ALL_DISCIPLINES.equals(di) && !c.getDiscipline().equals(di)) return false;
            if (dt != null && !ALL_DATES.equals(dt) && !Format.date(a.getDate()).equals(dt)) return false;
            if (ss != null && !ALL_STATUSES.equals(ss) && !a.getStatus().equals(ss)) return false;
            String text = (a.getId() + " " + s.getId() + " " + s.getName() + " " + c.getName() + " "
                    + a.getStatus() + " " + a.getRemarks()).toLowerCase();
            return q.isEmpty() || text.contains(q);
        }).sorted(Comparator.comparing(AttendanceRecord::getDate).reversed()
                .thenComparing(a -> DataStore.student(a.getStudentId()).getName()))
          .collect(Collectors.toList());

        model.setRowCount(0);
        shown.clear();
        for (AttendanceRecord a : rows) {
            ClassInfo c = DataStore.classInfo(a.getClassId());
            shown.add(a);
            model.addRow(new Object[] { a.getId(), Format.date(a.getDate()), DataStore.student(a.getStudentId()).getName(),
                    c.getName(), c.getDiscipline(), DataStore.instructor(c.getInstructorId()).getName(), a.getStatus() });
        }
        countLabel.setText("Showing " + rows.size() + " of " + DataStore.attendance.size() + " records");
    }

    private void viewSelected() {
        int i = table.getSelectedRow();
        if (i < 0) { UI.error(root, "Please select a record first."); return; }
        AttendanceRecord a = shown.get(i);
        ClassInfo c = DataStore.classInfo(a.getClassId());
        JPanel body = UI.details(
                "Record ID", a.getId(),
                "Date", Format.date(a.getDate()),
                "Student", DataStore.student(a.getStudentId()).getName() + " (" + a.getStudentId() + ")",
                "Class", c.getName(),
                "Discipline", c.getDiscipline(),
                "Instructor", DataStore.instructor(c.getInstructorId()).getName(),
                "Status", a.getStatus(),
                "Remarks", Format.orDash(a.getRemarks()));
        JButton close = UI.button("Close", UI.Kind.SECONDARY);
        JDialog d = UI.dialog(root, "Record Details", body, close);
        close.addActionListener(e -> d.dispose());
        d.setVisible(true);
    }
}
