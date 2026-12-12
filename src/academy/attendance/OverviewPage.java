package academy.attendance;

import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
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

/** Overview: summary cards, today's classes, sessions still needing attendance, class list and recent attendance. */
public class OverviewPage implements Page {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);

    private final AttendanceOfficerFrame frame;
    private JPanel root;
    private final JLabel cClasses, cStudents, cToday, cPending, cPresent, cAbsent, cLate, cRate;
    private final DefaultTableModel todayModel = UI.model("Time", "Class", "Venue", "Instructor", "Students", "Status");
    private final DefaultTableModel pendingModel = UI.model("Date", "Day", "Class", "Instructor", "Students", "Status");
    private final DefaultTableModel classModel = UI.model("ID", "Class", "Discipline", "Instructor", "Schedule", "Students", "Last Taken");
    private final DefaultTableModel recentModel = UI.model("Date", "Student", "Class", "Status");
    private final JTable todayTable, pendingTable, classTable;
    private final List<AttendanceSessions.Slot> todaySlots = new ArrayList<>();
    private final List<AttendanceSessions.Slot> pendingSlots = new ArrayList<>();
    private final JLabel todayNote = UI.subtitle(" ");
    private final JLabel pendingNote = UI.subtitle(" ");

    public OverviewPage(AttendanceOfficerFrame frame) {
        this.frame = frame;

        JPanel cards = UI.cardRow(4);
        cClasses = UI.statCard(cards, "Total Classes", Theme.MAIN_BLUE);
        cStudents = UI.statCard(cards, "Total Students", Theme.MAIN_BLUE);
        cToday = UI.statCard(cards, "Classes Today", Theme.MAIN_BLUE);
        cPending = UI.statCard(cards, "Sessions Missing Attendance", Theme.LATE);
        cPresent = UI.statCard(cards, "Present", Theme.PRESENT);
        cAbsent = UI.statCard(cards, "Absent", Theme.ABSENT);
        cLate = UI.statCard(cards, "Late", Theme.LATE);
        cRate = UI.statCard(cards, "Attendance Rate", Theme.MAIN_BLUE);

        /* today's classes */
        todayTable = UI.table(todayModel);
        todayTable.getColumnModel().getColumn(5).setCellRenderer(new UI.BadgeRenderer());
        UI.setColumnWidths(todayTable, 80, 200, 110, 140, 80, 110);
        JScrollPane todayScroll = UI.scroll(todayTable);
        todayScroll.setPreferredSize(new Dimension(800, 150));
        JButton takeToday = UI.button("Take Attendance");
        takeToday.addActionListener(e -> take(todayTable, todaySlots));
        JPanel todayBody = section(todayScroll, todayNote, takeToday);

        /* past sessions without attendance */
        pendingTable = UI.table(pendingModel);
        pendingTable.getColumnModel().getColumn(5).setCellRenderer(new UI.BadgeRenderer());
        UI.setColumnWidths(pendingTable, 100, 60, 200, 140, 80, 110);
        JScrollPane pendingScroll = UI.scroll(pendingTable);
        pendingScroll.setPreferredSize(new Dimension(800, 150));
        JButton takePending = UI.button("Take Attendance");
        takePending.addActionListener(e -> take(pendingTable, pendingSlots));
        JPanel pendingBody = section(pendingScroll, pendingNote, takePending);

        /* all classes */
        classTable = UI.table(classModel);
        UI.setColumnWidths(classTable, 50, 190, 100, 130, 150, 70, 100);
        JScrollPane classScroll = UI.scroll(classTable);
        classScroll.setPreferredSize(new Dimension(800, 190));
        JButton take = UI.button("Take Attendance for Selected Class", UI.Kind.SECONDARY);
        take.addActionListener(e -> {
            int row = classTable.getSelectedRow();
            if (row < 0) { UI.error(classTable, "Please select a class first."); return; }
            frame.takeAttendance((String) classModel.getValueAt(row, 0), LocalDate.now());
        });
        JPanel classBody = new JPanel(new BorderLayout(0, 10));
        classBody.setOpaque(false);
        classBody.add(classScroll, BorderLayout.CENTER);
        classBody.add(UI.toolbar(take), BorderLayout.SOUTH);

        JTable recentTable = UI.table(recentModel);
        recentTable.getColumnModel().getColumn(3).setCellRenderer(new UI.BadgeRenderer());
        JScrollPane recentScroll = UI.scroll(recentTable);
        recentScroll.setPreferredSize(new Dimension(800, 230));

        JPanel content = UI.stack(cards,
                UI.section("Today's Classes", todayBody),
                UI.section("Sessions Missing Attendance (last " + AttendanceSessions.PENDING_DAYS + " days)", pendingBody),
                UI.section("All Classes", classBody),
                UI.section("Recent Attendance", recentScroll));
        JScrollPane pageScroll = new JScrollPane(content);
        pageScroll.setBorder(null);
        pageScroll.getViewport().setBackground(Theme.WHITE);
        pageScroll.getVerticalScrollBar().setUnitIncrement(16);

        root = UI.page("Overview", "Welcome back, Attendance Officer. Here is today's work and the attendance summary.", pageScroll);
    }

    private static JPanel section(JComponent table, JLabel note, JButton button) {
        JPanel south = new JPanel(new BorderLayout());
        south.setOpaque(false);
        south.add(note, BorderLayout.WEST);
        south.add(UI.toolbar(button), BorderLayout.EAST);
        JPanel body = new JPanel(new BorderLayout(0, 10));
        body.setOpaque(false);
        body.add(table, BorderLayout.CENTER);
        body.add(south, BorderLayout.SOUTH);
        return body;
    }

    private void take(JTable table, List<AttendanceSessions.Slot> slots) {
        int row = table.getSelectedRow();
        if (row < 0) {
            if (slots.isEmpty()) { UI.info(table, "There is nothing here to take attendance for."); return; }
            UI.error(table, "Please select a class session first.");
            return;
        }
        AttendanceSessions.Slot slot = slots.get(row);
        String status = AttendanceSessions.status(slot.classInfo, slot.date);
        if ("Cancelled".equals(status)) { UI.error(table, "This session was cancelled by the instructor."); return; }
        if ("No Bookings".equals(status)) { UI.error(table, "No students booked this session."); return; }
        frame.takeAttendance(slot.classInfo.getId(), slot.date);
    }

    @Override public JComponent getComponent() { return root; }

    @Override
    public void refresh() {
        List<AttendanceRecord> all = DataStore.attendance;
        long present = count("Present"), absent = count("Absent"), late = count("Late");
        cClasses.setText(String.valueOf(DataStore.classes.size()));
        cStudents.setText(String.valueOf(DataStore.students.size()));
        cPresent.setText(String.valueOf(present));
        cAbsent.setText(String.valueOf(absent));
        cLate.setText(String.valueOf(late));
        cRate.setText(all.isEmpty() ? "0%" : Math.round((present + late) * 100.0 / all.size()) + "%");

        /* today */
        todaySlots.clear();
        todaySlots.addAll(AttendanceSessions.today());
        todayModel.setRowCount(0);
        for (AttendanceSessions.Slot s : todaySlots) {
            ClassInfo c = s.classInfo;
            todayModel.addRow(new Object[] { c.getTime().format(TIME), c.getName(), c.getVenue(),
                    DataStore.instructor(c.getInstructorId()).getName(),
                    AttendanceSessions.expectedStudents(c, s.date).size(), AttendanceSessions.status(c, s.date) });
        }
        cToday.setText(String.valueOf(todaySlots.size()));
        todayNote.setText(todaySlots.isEmpty() ? "No classes are scheduled today ("
                + LocalDate.now().getDayOfWeek().toString().charAt(0)
                + LocalDate.now().getDayOfWeek().toString().substring(1).toLowerCase(Locale.ROOT) + ")."
                : "Select a class and click Take Attendance once it has started.");

        /* pending */
        pendingSlots.clear();
        pendingSlots.addAll(AttendanceSessions.pending());
        pendingModel.setRowCount(0);
        for (AttendanceSessions.Slot s : pendingSlots) {
            ClassInfo c = s.classInfo;
            String day = s.date.getDayOfWeek().toString();
            pendingModel.addRow(new Object[] { Format.date(s.date), day.charAt(0) + day.substring(1, 3).toLowerCase(Locale.ROOT),
                    c.getName(), DataStore.instructor(c.getInstructorId()).getName(),
                    AttendanceSessions.expectedStudents(c, s.date).size(), "Not Taken" });
        }
        cPending.setText(String.valueOf(pendingSlots.size()));
        cPending.setForeground(pendingSlots.isEmpty() ? Theme.DARKER_BLUE : Theme.LATE);
        pendingNote.setText(pendingSlots.isEmpty() ? "All past sessions have attendance. Well done!"
                : pendingSlots.size() + " past session(s) still need attendance.");

        /* all classes */
        classModel.setRowCount(0);
        for (ClassInfo c : DataStore.classes) {
            LocalDate last = all.stream().filter(a -> a.getClassId().equals(c.getId()))
                    .map(AttendanceRecord::getDate).max(Comparator.naturalOrder()).orElse(null);
            classModel.addRow(new Object[] { c.getId(), c.getName(), c.getDiscipline(),
                    DataStore.instructor(c.getInstructorId()).getName(), c.getSchedule(),
                    c.getStudentIds().size(), Format.date(last) });
        }

        recentModel.setRowCount(0);
        List<AttendanceRecord> recent = all.stream()
                .sorted(Comparator.comparing(AttendanceRecord::getDate).thenComparing(AttendanceRecord::getId).reversed())
                .limit(10).collect(Collectors.toList());
        for (AttendanceRecord a : recent) {
            recentModel.addRow(new Object[] { Format.date(a.getDate()), DataStore.student(a.getStudentId()).getName(),
                    DataStore.className(a.getClassId()), a.getStatus() });
        }
    }

    private long count(String status) {
        return DataStore.attendance.stream().filter(a -> a.getStatus().equals(status)).count();
    }
}
