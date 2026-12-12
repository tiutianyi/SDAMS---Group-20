package academy.attendance;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.util.*;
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

/**
 * Manage Class Attendance: Add, View, Search, Update.
 * Attendance is taken per class session (one class on one date).
 */
public class ManageAttendancePage implements Page {

    /** A class + date that already has attendance. */
    private static class SessionRow {
        final String classId;
        final LocalDate date;
        int present, absent, late;
        SessionRow(String classId, LocalDate date) { this.classId = classId; this.date = date; }
    }

    private JPanel root;
    private final JTextField search = UI.textField(26);
    private final DefaultTableModel model = UI.model("Date", "Class", "Discipline", "Instructor", "Present", "Absent", "Late");
    private final JTable table = UI.table(model);
    private final List<SessionRow> shownRows = new ArrayList<>();

    public ManageAttendancePage() {
        JButton add = UI.button("+ Add Attendance");
        JButton view = UI.button("View", UI.Kind.SECONDARY);
        JButton update = UI.button("Update", UI.Kind.OUTLINE);
        add.addActionListener(e -> {
            AttendanceSessions.Slot slot = AttendanceSessions.suggested();   // a class that runs today / still needs attendance
            if (slot == null) { UI.error(root, "There are no classes yet."); return; }
            openTakeDialog(slot.classInfo.getId(), slot.date);
        });
        view.addActionListener(e -> { SessionRow r = selected(); if (r != null) viewSession(r); });
        update.addActionListener(e -> { SessionRow r = selected(); if (r != null) openTakeDialog(r.classId, r.date); });
        UI.onChange(search, this::refresh);

        table.getColumnModel().getColumn(4).setCellRenderer(new UI.BadgeRenderer("Present"));
        table.getColumnModel().getColumn(5).setCellRenderer(new UI.BadgeRenderer("Absent"));
        table.getColumnModel().getColumn(6).setCellRenderer(new UI.BadgeRenderer("Late"));
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) { SessionRow r = selected(); if (r != null) viewSession(r); }
            }
        });

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(UI.toolbar(UI.field("Search", search), UI.field(" ", view), UI.field(" ", update)), BorderLayout.WEST);
        top.add(UI.toolbar(UI.field(" ", add)), BorderLayout.EAST);

        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setOpaque(false);
        body.add(top, BorderLayout.NORTH);
        body.add(UI.scroll(table), BorderLayout.CENTER);

        root = UI.page("Manage Class Attendance",
                "Add, view, search and update attendance for each class session (Present / Absent / Late).", body);
    }

    @Override public JComponent getComponent() { return root; }

    /** Groups attendance records into sessions and shows them, newest first. */
    @Override
    public void refresh() {
        Map<String, SessionRow> map = new LinkedHashMap<>();
        for (AttendanceRecord a : DataStore.attendance) {
            SessionRow r = map.computeIfAbsent(a.getClassId() + "|" + a.getDate(), k -> new SessionRow(a.getClassId(), a.getDate()));
            switch (a.getStatus()) {
                case "Present": r.present++; break;
                case "Absent": r.absent++; break;
                default: r.late++;
            }
        }
        List<SessionRow> rows = new ArrayList<>(map.values());
        rows.sort(Comparator.comparing((SessionRow r) -> r.date).reversed());

        String q = search.getText().trim().toLowerCase();
        model.setRowCount(0);
        shownRows.clear();
        for (SessionRow r : rows) {
            ClassInfo c = DataStore.classInfo(r.classId);
            String instructor = DataStore.instructor(c.getInstructorId()).getName();
            String text = (c.getName() + " " + c.getDiscipline() + " " + instructor + " " + r.date + " " + Format.date(r.date)).toLowerCase();
            if (!q.isEmpty() && !text.contains(q)) continue;
            shownRows.add(r);
            model.addRow(new Object[] { Format.date(r.date), c.getName(), c.getDiscipline(), instructor,
                    String.valueOf(r.present), String.valueOf(r.absent), String.valueOf(r.late) });
        }
    }

    private SessionRow selected() {
        int i = table.getSelectedRow();
        if (i < 0) { UI.error(root, "Please select a class session first."); return null; }
        return shownRows.get(i);
    }

    /* ---------------- View ---------------- */

    private void viewSession(SessionRow r) {
        ClassInfo c = DataStore.classInfo(r.classId);
        DefaultTableModel m = UI.model("Student ID", "Name", "Status", "Remarks");
        for (AttendanceRecord a : recordsFor(r.classId, r.date)) {
            m.addRow(new Object[] { a.getStudentId(), DataStore.student(a.getStudentId()).getName(),
                    a.getStatus(), Format.orDash(a.getRemarks()) });
        }
        JTable t = UI.table(m);
        t.getColumnModel().getColumn(2).setCellRenderer(new UI.BadgeRenderer());
        JScrollPane sp = UI.scroll(t);
        sp.setPreferredSize(new Dimension(560, 220));

        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.add(UI.details("Class", c.getName(), "Discipline", c.getDiscipline(),
                "Instructor", DataStore.instructor(c.getInstructorId()).getName(),
                "Schedule", c.getSchedule(), "Date", Format.date(r.date)), BorderLayout.NORTH);
        body.add(sp, BorderLayout.CENTER);

        JButton close = UI.button("Close", UI.Kind.SECONDARY);
        JDialog d = UI.dialog(root, "Attendance Details", body, close);
        close.addActionListener(e -> d.dispose());
        d.setVisible(true);
    }

    private List<AttendanceRecord> recordsFor(String classId, LocalDate date) {
        return DataStore.attendance.stream()
                .filter(a -> a.getClassId().equals(classId) && a.getDate().equals(date))
                .collect(Collectors.toList());
    }

    /* ---------------- Add / Update ---------------- */

    /** Opens the take-attendance dialog. If the class already has attendance on that date, it becomes an update. */
    public void openTakeDialog(String classId, LocalDate date) {
        JComboBox<ClassInfo> classCombo = UI.combo();
        for (ClassInfo c : DataStore.classes) classCombo.addItem(c);
        classCombo.setSelectedItem(DataStore.classInfo(classId));
        classCombo.setPreferredSize(new Dimension(260, 34));
        JSpinner dateSpin = UI.dateSpinner(date);

        DefaultTableModel m = new DefaultTableModel(new String[] { "Student ID", "Name", "Status", "Remarks" }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return c >= 2; }
        };
        JTable t = UI.table(m);
        JComboBox<String> statusEditor = UI.combo();
        for (String st : AttendanceRecord.STATUSES) statusEditor.addItem(st);
        statusEditor.setFont(Theme.font(13));
        t.getColumnModel().getColumn(2).setCellEditor(new DefaultCellEditor(statusEditor));
        t.getColumnModel().getColumn(2).setCellRenderer(new UI.BadgeRenderer());
        UI.setColumnWidths(t, 80, 200, 110, 200);
        t.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        JScrollPane sp = UI.scroll(t);
        sp.setPreferredSize(new Dimension(620, 240));

        JLabel note = UI.subtitle(" ");
        JButton allPresent = UI.button("Mark all Present", UI.Kind.OUTLINE);
        allPresent.addActionListener(e -> {
            if (t.isEditing()) t.getCellEditor().stopCellEditing();
            for (int i = 0; i < m.getRowCount(); i++) m.setValueAt("Present", i, 2);
        });

        JLabel tip = UI.subtitle("Click a Status cell to choose Present / Absent / Late.");
        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.add(UI.toolbar(UI.field("Class", classCombo), UI.field("Date", dateSpin)), BorderLayout.NORTH);
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        bar.add(tip, BorderLayout.WEST);
        bar.add(allPresent, BorderLayout.EAST);
        top.add(bar, BorderLayout.SOUTH);
        top.setOpaque(false);

        JPanel body = new JPanel(new BorderLayout(0, 10));
        body.add(top, BorderLayout.NORTH);
        body.add(sp, BorderLayout.CENTER);
        body.add(note, BorderLayout.SOUTH);

        JButton cancel = UI.button("Cancel", UI.Kind.SECONDARY);
        JButton save = UI.button("Save Attendance");
        JDialog d = UI.dialog(root, "Add / Update Attendance", body, cancel, save);

        Runnable load = () -> {
            if (t.isEditing()) t.getCellEditor().cancelCellEditing();
            ClassInfo c = (ClassInfo) classCombo.getSelectedItem();
            LocalDate day = UI.getDate(dateSpin);
            List<AttendanceRecord> existing = recordsFor(c.getId(), day);
            List<String> expected = AttendanceSessions.expectedStudents(c, day);
            boolean oldSession = AttendanceSessions.usesEnrolment(day);
            m.setRowCount(0);
            for (String sid : expected) {
                AttendanceRecord rec = existing.stream().filter(a -> a.getStudentId().equals(sid)).findFirst().orElse(null);
                m.addRow(new Object[] { sid, DataStore.student(sid).getName(),
                        rec == null ? "" : rec.getStatus(), rec == null ? "" : rec.getRemarks() });
            }
            if (academy.instructor.CancelledSessionStore.isCancelled(c.getId(), day)) {
                String reason = academy.instructor.CancelledSessionStore.getReason(c.getId(), day);
                note.setText("This session was CANCELLED by the instructor" + (reason == null || reason.isEmpty() ? "." : ": " + reason));
            }
            else if (expected.isEmpty()) note.setText(oldSession
                    ? "No students are enrolled in this class yet. Add them in Manage Students."
                    : "No students booked this class on " + Format.date(day) + ", so there is no attendance to take.");
            else if (!existing.isEmpty()) note.setText("Attendance already exists for this class and date. Saving will UPDATE it.");
            else if (!AttendanceSessions.isScheduled(c, day)) note.setText("Note: " + c.getName() + " is normally held on " + c.getSchedule() + ".");
            else note.setText(expected.size() + (oldSession ? " enrolled" : " booked") + " student(s). Choose a status for each student, then save.");
        };
        classCombo.addActionListener(e -> load.run());
        dateSpin.addChangeListener(e -> load.run());
        load.run();

        cancel.addActionListener(e -> d.dispose());
        save.addActionListener(e -> {
            if (t.isEditing()) t.getCellEditor().stopCellEditing();
            ClassInfo c = (ClassInfo) classCombo.getSelectedItem();
            LocalDate day = UI.getDate(dateSpin);
            if (m.getRowCount() == 0) { UI.error(d, "There are no students to mark for this class on this date."); return; }
            if (day.isAfter(LocalDate.now())) { UI.error(d, "You cannot take attendance for a future date."); return; }
            if (academy.instructor.CancelledSessionStore.isCancelled(c.getId(), day)) {
                UI.error(d, "This session was cancelled by the instructor, so there is no attendance to take."); return;
            }
            if (!AttendanceSessions.isScheduled(c, day) && recordsFor(c.getId(), day).isEmpty()
                    && !UI.confirm(d, c.getName() + " is normally held on " + c.getSchedule() + ", not on "
                            + day.getDayOfWeek().toString().charAt(0) + day.getDayOfWeek().toString().substring(1).toLowerCase()
                            + ".\n\nSave attendance for " + Format.date(day) + " anyway?")) return;
            int missing = 0;
            for (int i = 0; i < m.getRowCount(); i++) if (String.valueOf(m.getValueAt(i, 2)).isEmpty()) missing++;
            if (missing > 0) { UI.error(d, "Please choose a status for every student (" + missing + " left)."); return; }

            int added = 0, updated = 0;
            for (int i = 0; i < m.getRowCount(); i++) {
                String sid = (String) m.getValueAt(i, 0);
                String status = (String) m.getValueAt(i, 2);
                String remarks = String.valueOf(m.getValueAt(i, 3)).trim();
                AttendanceRecord rec = recordsFor(c.getId(), day).stream()
                        .filter(a -> a.getStudentId().equals(sid)).findFirst().orElse(null);
                if (rec != null) { rec.setStatus(status); rec.setRemarks(remarks); updated++; }
                else {
                    DataStore.attendance.add(new AttendanceRecord(DataStore.nextAttendanceId(), c.getId(), sid, day, status, remarks));
                    added++;
                }
            }
            DataStore.saveAttendance();
            d.dispose();
            refresh();
            UI.info(root, updated > 0 ? "Attendance updated for " + updated + " student(s)."
                                      : "Attendance added for " + added + " student(s).");
        });

        d.pack();
        d.setLocationRelativeTo(root);
        d.setVisible(true);
    }
}
