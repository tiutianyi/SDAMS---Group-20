package academy.attendance;

import java.awt.*;
import java.awt.print.PrinterException;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;

import academy.common.Page;
import academy.common.Theme;
import academy.common.UI;
import academy.data.DataStore;
import academy.model.AttendanceRecord;
import academy.model.ClassInfo;
import academy.model.Student;

/**
 * Attendance Report: View, Search, Total Classes Attended / Absent / Late, Filter by Student / Class.
 * Classes Attended = Present + Late.
 */
public class AttendanceReportPage implements Page {

    private JPanel root;
    private final JTextField search = UI.textField(18);
    private final JComboBox<Object> fStudent = UI.combo(), fClass = UI.combo();
    private final JLabel tAttended, tPresent, tAbsent, tLate;
    private final DefaultTableModel model = UI.model("Student ID", "Student", "Class", "Total Sessions",
            "Classes Attended", "Present", "Absent", "Late", "Attendance Rate");
    private final JTable table = UI.table(model);
    private boolean loading;

    public AttendanceReportPage() {
        JPanel cards = UI.cardRow(4);
        tAttended = UI.statCard(cards, "Total Classes Attended", Theme.MAIN_BLUE);
        tPresent = UI.statCard(cards, "Total Present", Theme.PRESENT);
        tAbsent = UI.statCard(cards, "Total Absent", Theme.ABSENT);
        tLate = UI.statCard(cards, "Total Late", Theme.LATE);

        UI.onChange(search, this::applyFilters);
        for (JComboBox<Object> c : List.of(fStudent, fClass)) {
            c.setPreferredSize(new Dimension(200, 34));
            UI.onSelect(c, () -> { if (!loading) applyFilters(); });
        }
        JButton clear = UI.button("Clear", UI.Kind.SECONDARY);
        clear.addActionListener(e -> {
            loading = true;
            search.setText("");
            fStudent.setSelectedIndex(0);
            fClass.setSelectedIndex(0);
            loading = false;
            applyFilters();
        });
        JButton print = UI.button("Print Report");
        print.addActionListener(e -> {
            try {
                table.print(JTable.PrintMode.FIT_WIDTH, new MessageFormat(academy.common.Brand.NAME + " - Attendance Report"),
                        new MessageFormat("Page {0}"));
            } catch (PrinterException ex) {
                UI.error(table, "Could not print: " + ex.getMessage());
            }
        });

        table.getColumnModel().getColumn(5).setCellRenderer(new UI.BadgeRenderer("Present"));
        table.getColumnModel().getColumn(6).setCellRenderer(new UI.BadgeRenderer("Absent"));
        table.getColumnModel().getColumn(7).setCellRenderer(new UI.BadgeRenderer("Late"));
        table.getColumnModel().getColumn(8).setCellRenderer(new RateRenderer());
        UI.setColumnWidths(table, 80, 190, 190, 100, 120, 80, 80, 70, 150);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(UI.toolbar(UI.field("Search", search), UI.field("Student", fStudent), UI.field("Class", fClass),
                UI.field(" ", clear)), BorderLayout.WEST);
        top.add(UI.toolbar(UI.field(" ", print)), BorderLayout.EAST);

        JPanel north = new JPanel(new BorderLayout(0, 16));
        north.setOpaque(false);
        north.add(top, BorderLayout.NORTH);
        north.add(cards, BorderLayout.SOUTH);

        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setOpaque(false);
        body.add(north, BorderLayout.NORTH);
        body.add(UI.scroll(table), BorderLayout.CENTER);
        body.add(UI.subtitle("* Classes Attended = Present + Late"), BorderLayout.SOUTH);

        root = UI.page("Attendance Report", "Totals of classes attended, absent and late for each student.", body);
    }

    @Override public JComponent getComponent() { return root; }

    @Override
    public void refresh() {
        loading = true;
        refill(fStudent, "All Students", new ArrayList<>(DataStore.students));
        refill(fClass, "All Classes", new ArrayList<>(DataStore.classes));
        loading = false;
        applyFilters();
    }

    private void refill(JComboBox<Object> c, String all, List<Object> items) {
        Object keep = c.getSelectedItem();
        c.removeAllItems();
        c.addItem(all);
        for (Object o : items) c.addItem(o);
        if (keep != null) c.setSelectedItem(keep);
        if (c.getSelectedIndex() < 0) c.setSelectedIndex(0);
    }

    private void applyFilters() {
        String q = search.getText().trim().toLowerCase();
        Object st = fStudent.getSelectedItem(), cl = fClass.getSelectedItem();

        List<Object[]> rows = new ArrayList<>();
        int sumAttended = 0, sumPresent = 0, sumAbsent = 0, sumLate = 0;

        for (ClassInfo c : DataStore.classes) {
            if (cl instanceof ClassInfo && !((ClassInfo) cl).getId().equals(c.getId())) continue;
            for (String sid : c.getStudentIds()) {
                if (st instanceof Student && !((Student) st).getId().equals(sid)) continue;
                Student s = DataStore.student(sid);
                if (!q.isEmpty() && !(s.getName().toLowerCase().contains(q) || sid.toLowerCase().contains(q))) continue;

                int present = 0, absent = 0, late = 0;
                for (AttendanceRecord a : DataStore.attendance) {
                    if (!a.getClassId().equals(c.getId()) || !a.getStudentId().equals(sid)) continue;
                    if (a.getStatus().equals("Present")) present++;
                    else if (a.getStatus().equals("Absent")) absent++;
                    else late++;
                }
                int total = present + absent + late, attended = present + late;
                int rate = total == 0 ? 0 : (int) Math.round(attended * 100.0 / total);
                rows.add(new Object[] { sid, s.getName(), c.getName(), total, attended,
                        String.valueOf(present), String.valueOf(absent), String.valueOf(late), rate });
                sumAttended += attended; sumPresent += present; sumAbsent += absent; sumLate += late;
            }
        }
        rows.sort(Comparator.comparing((Object[] r) -> (String) r[1]).thenComparing(r -> (String) r[2]));

        model.setRowCount(0);
        for (Object[] r : rows) model.addRow(r);
        tAttended.setText(String.valueOf(sumAttended));
        tPresent.setText(String.valueOf(sumPresent));
        tAbsent.setText(String.valueOf(sumAbsent));
        tLate.setText(String.valueOf(sumLate));
    }

    /** Shows the attendance rate as a progress bar with the percentage. */
    private static class RateRenderer extends JProgressBar implements TableCellRenderer {
        RateRenderer() {
            super(0, 100);
            setStringPainted(true);
            setFont(Theme.bold(11));
            setForeground(Theme.MAIN_BLUE);
            setBackground(Theme.LIGHT_BLUE);
            setBorder(BorderFactory.createEmptyBorder(9, 10, 9, 10));
            setBorderPainted(false);
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
            int rate = v instanceof Integer ? (Integer) v : 0;
            setValue(rate);
            setString(rate + "%");
            return this;
        }
    }
}
