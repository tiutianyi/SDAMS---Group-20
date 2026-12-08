package academy.attendance;

import java.awt.*;
import java.time.LocalDate;
import java.util.Comparator;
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

/** Overview: summary cards, class list and recent attendance. */
public class OverviewPage implements Page {

    private final AttendanceOfficerFrame frame;
    private JPanel root;
    private final JLabel cClasses, cStudents, cPresent, cAbsent, cLate, cRate;
    private final DefaultTableModel classModel = UI.model("ID", "Class", "Discipline", "Instructor", "Schedule", "Students", "Last Taken");
    private final DefaultTableModel recentModel = UI.model("Date", "Student", "Class", "Status");
    private final JTable classTable;

    public OverviewPage(AttendanceOfficerFrame frame) {
        this.frame = frame;

        JPanel cards = UI.cardRow(6);
        cClasses = UI.statCard(cards, "Total Classes", Theme.MAIN_BLUE);
        cStudents = UI.statCard(cards, "Total Students", Theme.MAIN_BLUE);
        cPresent = UI.statCard(cards, "Present", Theme.PRESENT);
        cAbsent = UI.statCard(cards, "Absent", Theme.ABSENT);
        cLate = UI.statCard(cards, "Late", Theme.LATE);
        cRate = UI.statCard(cards, "Attendance Rate", Theme.MAIN_BLUE);

        classTable = UI.table(classModel);
        UI.setColumnWidths(classTable, 50, 190, 100, 130, 150, 70, 100);
        JScrollPane classScroll = UI.scroll(classTable);
        classScroll.setPreferredSize(new Dimension(800, 190));

        JButton take = UI.button("Take Attendance for Selected Class");
        take.addActionListener(e -> {
            int row = classTable.getSelectedRow();
            if (row < 0) { UI.error(classTable, "Please select a class first."); return; }
            frame.takeAttendance((String) classModel.getValueAt(row, 0));
        });
        JPanel classBody = new JPanel(new BorderLayout(0, 10));
        classBody.setOpaque(false);
        classBody.add(classScroll, BorderLayout.CENTER);
        classBody.add(UI.toolbar(take), BorderLayout.SOUTH);

        JTable recentTable = UI.table(recentModel);
        recentTable.getColumnModel().getColumn(3).setCellRenderer(new UI.BadgeRenderer());
        JScrollPane recentScroll = UI.scroll(recentTable);
        recentScroll.setPreferredSize(new Dimension(800, 230));

        JPanel content = UI.stack(cards, UI.section("Classes", classBody), UI.section("Recent Attendance", recentScroll));
        JScrollPane pageScroll = new JScrollPane(content);
        pageScroll.setBorder(null);
        pageScroll.getViewport().setBackground(Theme.WHITE);
        pageScroll.getVerticalScrollBar().setUnitIncrement(16);

        root = UI.page("Overview", "Welcome back, Attendance Officer. Here is the attendance summary.", pageScroll);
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
