package academy.attendance;

import java.awt.*;
import java.awt.print.PrinterException;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.YearMonth;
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
    /** Students below this attendance rate are highlighted as low attendance. */
    public static final int LOW_RATE = 75;

    private final JComboBox<Object> fStudent = UI.combo(), fClass = UI.combo(), fMonth = UI.combo();
    private final JLabel tAttended, tPresent, tAbsent, tLate, tLow;
    private final DefaultTableModel model = UI.model("Student ID", "Student", "Class", "Total Sessions",
            "Classes Attended", "Present", "Absent", "Late", "Attendance Rate");
    private final JTable table = UI.table(model);
    private boolean loading;

    public AttendanceReportPage() {
        JPanel cards = UI.cardRow(5);
        tAttended = UI.statCard(cards, "Total Classes Attended", Theme.MAIN_BLUE);
        tPresent = UI.statCard(cards, "Total Present", Theme.PRESENT);
        tAbsent = UI.statCard(cards, "Total Absent", Theme.ABSENT);
        tLate = UI.statCard(cards, "Total Late", Theme.LATE);
        tLow = UI.statCard(cards, "Below " + LOW_RATE + "% Attendance", Theme.ABSENT);

        UI.onChange(search, this::applyFilters);
        for (JComboBox<Object> c : List.of(fStudent, fClass, fMonth)) {
            c.setPreferredSize(new Dimension(c == fMonth ? 150 : 190, 34));
            UI.onSelect(c, () -> { if (!loading) applyFilters(); });
        }
        JButton clear = UI.button("Clear", UI.Kind.SECONDARY);
        clear.addActionListener(e -> {
            loading = true;
            search.setText("");
            fStudent.setSelectedIndex(0);
            fClass.setSelectedIndex(0);
            fMonth.setSelectedIndex(0);
            loading = false;
            applyFilters();
        });
        JButton export = UI.button("Export CSV", UI.Kind.SECONDARY);
        export.addActionListener(e -> chooseAndExport());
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
                UI.field("Month", fMonth), UI.field(" ", clear)), BorderLayout.WEST);
        JPanel actions = new JPanel(new BorderLayout());
        actions.setOpaque(false);
        actions.add(UI.toolbar(export, print), BorderLayout.EAST);

        JPanel north = new JPanel(new BorderLayout(0, 16));
        north.setOpaque(false);
        north.add(top, BorderLayout.NORTH);
        north.add(cards, BorderLayout.CENTER);
        north.add(actions, BorderLayout.SOUTH);

        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setOpaque(false);
        body.add(north, BorderLayout.NORTH);
        body.add(UI.scroll(table), BorderLayout.CENTER);
        JLabel foot = UI.subtitle("* Classes Attended = Present + Late.   Red rate = below " + LOW_RATE
                + "% attendance (low attendance warning).");
        body.add(foot, BorderLayout.SOUTH);

        root = UI.page("Attendance Report", "Totals of classes attended, absent and late for each student, by class and month.", body);
    }

    @Override public JComponent getComponent() { return root; }

    @Override
    public void refresh() {
        loading = true;
        refill(fStudent, "All Students", new ArrayList<>(DataStore.students));
        refill(fClass, "All Classes", new ArrayList<>(DataStore.classes));
        List<Object> months = new ArrayList<>();
        DataStore.attendance.stream().map(a -> YearMonth.from(a.getDate())).distinct()
                .sorted(Comparator.reverseOrder()).forEach(m -> months.add(new MonthOption(m)));
        refill(fMonth, "All Months", months);
        loading = false;
        applyFilters();
    }

    private void refill(JComboBox<Object> c, String all, List<Object> items) {
        Object keep = c.getSelectedItem();
        c.removeAllItems();
        c.addItem(all);
        for (Object o : items) c.addItem(o);
        c.setSelectedIndex(0);
        if (keep != null) {
            for (int i = 0; i < c.getItemCount(); i++) if (c.getItemAt(i).toString().equals(keep.toString())) c.setSelectedIndex(i);
        }
    }

    private void applyFilters() {
        String q = search.getText().trim().toLowerCase();
        Object st = fStudent.getSelectedItem(), cl = fClass.getSelectedItem(), mo = fMonth.getSelectedItem();
        YearMonth month = mo instanceof MonthOption ? ((MonthOption) mo).month : null;

        List<Object[]> rows = new ArrayList<>();
        int sumAttended = 0, sumPresent = 0, sumAbsent = 0, sumLate = 0;
        java.util.Set<String> low = new java.util.HashSet<>();

        for (ClassInfo c : DataStore.classes) {
            if (cl instanceof ClassInfo && !((ClassInfo) cl).getId().equals(c.getId())) continue;
            for (String sid : c.getStudentIds()) {
                if (st instanceof Student && !((Student) st).getId().equals(sid)) continue;
                Student s = DataStore.student(sid);
                if (!q.isEmpty() && !(s.getName().toLowerCase().contains(q) || sid.toLowerCase().contains(q))) continue;

                int present = 0, absent = 0, late = 0;
                for (AttendanceRecord a : DataStore.attendance) {
                    if (!a.getClassId().equals(c.getId()) || !a.getStudentId().equals(sid)) continue;
                    if (month != null && !YearMonth.from(a.getDate()).equals(month)) continue;
                    if (a.getStatus().equals("Present")) present++;
                    else if (a.getStatus().equals("Absent")) absent++;
                    else late++;
                }
                int total = present + absent + late, attended = present + late;
                if (month != null && total == 0) continue;          // nothing in that month for this student/class
                int rate = total == 0 ? -1 : (int) Math.round(attended * 100.0 / total);   // -1 = no records yet
                if (rate >= 0 && rate < LOW_RATE) low.add(sid);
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
        tLow.setText(low.size() + (low.size() == 1 ? " student" : " students"));
    }

    /* ---------------- Export ---------------- */

    private void chooseAndExport() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export Attendance Report");
        Object mo = fMonth.getSelectedItem();
        String suffix = mo instanceof MonthOption ? "_" + ((MonthOption) mo).month : "";
        chooser.setSelectedFile(new File("Attendance_Report" + suffix + ".csv"));
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("CSV file (opens in Excel)", "csv"));
        if (chooser.showSaveDialog(root) != JFileChooser.APPROVE_OPTION) return;
        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".csv")) file = new File(file.getParentFile(), file.getName() + ".csv");
        if (file.exists() && !UI.confirm(root, file.getName() + " already exists. Replace it?")) return;
        try {
            int rows = exportCsv(file);
            UI.info(root, "Exported " + rows + " row(s) to:\n" + file.getAbsolutePath());
        } catch (IOException ex) {
            UI.error(root, "Could not export: " + ex.getMessage());
        }
    }

    /** Writes the rows currently shown in the table to a CSV file. Returns the number of rows written. */
    int exportCsv(File file) throws IOException {
        List<String> lines = new ArrayList<>();
        StringBuilder head = new StringBuilder();
        for (int c = 0; c < model.getColumnCount(); c++) head.append(c == 0 ? "" : ",").append(csv(model.getColumnName(c)));
        lines.add(head.toString());
        for (int r = 0; r < model.getRowCount(); r++) {
            StringBuilder line = new StringBuilder();
            for (int c = 0; c < model.getColumnCount(); c++) {
                Object v = model.getValueAt(r, c);
                String text = c == 8 ? rateText(v) : String.valueOf(v);
                line.append(c == 0 ? "" : ",").append(csv(text));
            }
            lines.add(line.toString());
        }
        Files.write(file.toPath(), lines, StandardCharsets.UTF_8);
        return model.getRowCount();
    }

    private static String rateText(Object v) {
        int rate = v instanceof Integer ? (Integer) v : -1;
        return rate < 0 ? "No records" : rate + "%";
    }

    private static String csv(String value) {
        String v = value == null ? "" : value;
        return v.contains(",") || v.contains("\"") || v.contains("\n") ? "\"" + v.replace("\"", "\"\"") + "\"" : v;
    }

    /** A month in the Month filter, shown like "December 2026". */
    private static final class MonthOption {
        final YearMonth month;
        MonthOption(YearMonth month) { this.month = month; }
        @Override public String toString() { return academy.data.Format.month(month); }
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
            int rate = v instanceof Integer ? (Integer) v : -1;
            setValue(Math.max(rate, 0));
            setString(rate < 0 ? "No records" : rate + "%");
            boolean lowRate = rate >= 0 && rate < LOW_RATE;
            setForeground(lowRate ? Theme.ABSENT : Theme.MAIN_BLUE);
            setBackground(lowRate ? Theme.ABSENT_BG : Theme.LIGHT_BLUE);
            return this;
        }
    }
}
