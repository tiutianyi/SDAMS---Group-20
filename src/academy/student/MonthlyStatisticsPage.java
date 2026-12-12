package academy.student;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

import academy.common.Page;
import academy.common.Theme;
import academy.common.UI;
import academy.data.DataStore;
import academy.data.Format;
import academy.model.AttendanceRecord;
import academy.model.ClassInfo;
import academy.model.Payment;

/**
 * Monthly Statistics: how many classes the student attended each month.
 * Attendance comes from the Attendance Officer's records:
 * Attended = Present + Late, Absent is shown separately.
 */
public class MonthlyStatisticsPage implements Page {

    private static final int MONTHS_SHOWN = 6;

    private final String studentId;
    private JPanel root;
    private final JComboBox<YearMonth> monthCombo = UI.combo();
    private final JLabel cAttended, cAbsent, cLate, cRate, cSpent;
    private final BarChart chart = new BarChart();
    private final DefaultTableModel model = UI.model("Class", "Discipline", "Present", "Late", "Absent", "Attended", "Attendance Rate");
    private boolean loading;

    public MonthlyStatisticsPage(String studentId) {
        this.studentId = studentId;

        monthCombo.setPreferredSize(new Dimension(200, 34));
        monthCombo.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                return super.getListCellRendererComponent(l, v instanceof YearMonth ? Format.month((YearMonth) v) : v, i, s, f);
            }
        });
        monthCombo.addActionListener(e -> { if (!loading) showMonth(); });
        chart.onMonthClicked = m -> monthCombo.setSelectedItem(m);

        JPanel cards = UI.cardRow(5);
        cAttended = UI.statCard(cards, "Classes Attended", Theme.MAIN_BLUE);
        cLate = UI.statCard(cards, "Late", Theme.LATE);
        cAbsent = UI.statCard(cards, "Absent", Theme.ABSENT);
        cRate = UI.statCard(cards, "Attendance Rate", Theme.PRESENT);
        cSpent = UI.statCard(cards, "Amount Spent", Theme.DARK_BLUE);

        chart.setPreferredSize(new Dimension(800, 260));
        JTable table = UI.table(model);
        table.getColumnModel().getColumn(2).setCellRenderer(new UI.BadgeRenderer("Present"));
        table.getColumnModel().getColumn(3).setCellRenderer(new UI.BadgeRenderer("Late"));
        table.getColumnModel().getColumn(4).setCellRenderer(new UI.BadgeRenderer("Absent"));
        JScrollPane tableScroll = UI.scroll(table);
        tableScroll.setPreferredSize(new Dimension(800, 170));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(UI.toolbar(UI.field("Month", monthCombo)), BorderLayout.WEST);
        top.add(UI.subtitle("Attended = Present + Late (from the Attendance Officer's records). Click a bar to select its month."),
                BorderLayout.SOUTH);

        JPanel content = UI.stack(top, cards,
                UI.section("Classes Attended per Month (last " + MONTHS_SHOWN + " months)", chart),
                UI.section("Breakdown by Class", tableScroll));
        JScrollPane pageScroll = new JScrollPane(content);
        pageScroll.setBorder(null);
        pageScroll.getViewport().setBackground(Theme.WHITE);
        pageScroll.getVerticalScrollBar().setUnitIncrement(16);

        root = UI.page("Monthly Statistics", "See how many classes you attended each month.", pageScroll);
    }

    @Override public JComponent getComponent() { return root; }

    @Override
    public void refresh() {
        loading = true;
        Object keep = monthCombo.getSelectedItem();
        monthCombo.removeAllItems();
        YearMonth now = YearMonth.now();
        for (int i = 0; i < 12; i++) monthCombo.addItem(now.minusMonths(i));
        monthCombo.setSelectedItem(keep != null ? keep : now);
        loading = false;
        showMonth();
    }

    private boolean inMonth(AttendanceRecord a, YearMonth m) {
        return a.getStudentId().equals(studentId) && YearMonth.from(a.getDate()).equals(m);
    }

    private void showMonth() {
        YearMonth m = (YearMonth) monthCombo.getSelectedItem();
        if (m == null) return;

        int present = 0, late = 0, absent = 0;
        for (AttendanceRecord a : DataStore.attendance) {
            if (!inMonth(a, m)) continue;
            switch (a.getStatus()) {
                case "Present": present++; break;
                case "Late": late++; break;
                default: absent++;
            }
        }
        int attended = present + late, total = attended + absent;
        cAttended.setText(String.valueOf(attended));
        cLate.setText(String.valueOf(late));
        cAbsent.setText(String.valueOf(absent));
        cRate.setText(total == 0 ? "-" : Math.round(attended * 100.0 / total) + "%");
        double spent = DataStore.payments.stream()
                .filter(p -> p.getStudentId().equals(studentId) && p.getMonth().equals(m))
                .mapToDouble(Payment::getAmount).sum();
        cSpent.setText(Format.rm(spent));
        cSpent.setFont(Theme.bold(20));

        /* chart: the selected month and the months before it */
        List<YearMonth> months = new ArrayList<>();
        List<Integer> att = new ArrayList<>(), abs = new ArrayList<>();
        for (int i = MONTHS_SHOWN - 1; i >= 0; i--) {
            YearMonth mm = m.minusMonths(i);
            int a1 = 0, a2 = 0;
            for (AttendanceRecord a : DataStore.attendance) {
                if (!inMonth(a, mm)) continue;
                if ("Absent".equals(a.getStatus())) a2++; else a1++;
            }
            months.add(mm); att.add(a1); abs.add(a2);
        }
        chart.setData(months, att, abs, m);

        /* table: per class */
        model.setRowCount(0);
        for (ClassInfo c : DataStore.classes) {
            int p = 0, l = 0, ab = 0;
            for (AttendanceRecord a : DataStore.attendance) {
                if (!inMonth(a, m) || !a.getClassId().equals(c.getId())) continue;
                if ("Present".equals(a.getStatus())) p++;
                else if ("Late".equals(a.getStatus())) l++;
                else ab++;
            }
            if (p + l + ab == 0) continue;
            model.addRow(new Object[] { c.getName(), c.getDiscipline(), String.valueOf(p), String.valueOf(l),
                    String.valueOf(ab), p + l, Math.round((p + l) * 100.0 / (p + l + ab)) + "%" });
        }
        if (model.getRowCount() == 0) model.addRow(new Object[] { "No attendance recorded in " + Format.month(m), "", "", "", "", "", "" });
    }

    /* ======================================================= */
    /*  Simple grouped bar chart drawn with Java 2D            */
    /* ======================================================= */

    private static class BarChart extends JComponent {
        private List<YearMonth> months = new ArrayList<>();
        private List<Integer> attended = new ArrayList<>(), absent = new ArrayList<>();
        private YearMonth selected;
        private final List<Rectangle> hitBoxes = new ArrayList<>();
        java.util.function.Consumer<YearMonth> onMonthClicked = m -> { };

        BarChart() {
            setBorder(new EmptyBorder(4, 4, 4, 4));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) {
                    for (int i = 0; i < hitBoxes.size(); i++) {
                        if (hitBoxes.get(i).contains(e.getPoint())) { onMonthClicked.accept(months.get(i)); return; }
                    }
                }
            });
        }

        void setData(List<YearMonth> m, List<Integer> att, List<Integer> abs, YearMonth sel) {
            months = m; attended = att; absent = abs; selected = sel;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            g.setColor(Theme.WHITE);
            g.fillRect(0, 0, w, h);
            hitBoxes.clear();
            if (months.isEmpty()) { g.dispose(); return; }

            int left = 44, right = 20, top = 30, bottom = 34;
            int plotW = w - left - right, plotH = h - top - bottom;

            int max = 1;
            for (int i = 0; i < months.size(); i++) max = Math.max(max, Math.max(attended.get(i), absent.get(i)));
            int step = Math.max(1, (int) Math.ceil(max / 4.0));
            int axisMax = step * 4;

            /* legend */
            g.setFont(Theme.font(12));
            legend(g, w - right - 190, 8, Theme.MAIN_BLUE, "Attended");
            legend(g, w - right - 95, 8, Theme.ABSENT, "Absent");

            /* grid lines + y labels */
            FontMetrics fm = g.getFontMetrics();
            for (int v = 0; v <= axisMax; v += step) {
                int y = top + plotH - (int) Math.round(v * plotH / (double) axisMax);
                g.setColor(Theme.LIGHT_BLUE);
                g.drawLine(left, y, left + plotW, y);
                g.setColor(Theme.GRAY);
                String s = String.valueOf(v);
                g.drawString(s, left - 8 - fm.stringWidth(s), y + fm.getAscent() / 2 - 1);
            }

            /* bars */
            int groupW = plotW / months.size();
            int barW = Math.min(34, (groupW - 24) / 2);
            for (int i = 0; i < months.size(); i++) {
                int gx = left + i * groupW;
                boolean sel = months.get(i).equals(selected);
                if (sel) {
                    g.setColor(Theme.ROW_HOVER);
                    g.fillRoundRect(gx + 4, top - 6, groupW - 8, plotH + bottom, 12, 12);
                }
                int cx = gx + groupW / 2;
                bar(g, cx - barW - 2, barW, attended.get(i), axisMax, top, plotH, Theme.MAIN_BLUE);
                bar(g, cx + 2, barW, absent.get(i), axisMax, top, plotH, Theme.ABSENT);

                String label = months.get(i).getMonth().getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.ENGLISH)
                        + " " + (months.get(i).getYear() % 100);
                g.setFont(sel ? Theme.bold(12) : Theme.font(12));
                g.setColor(sel ? Theme.DARKER_BLUE : Theme.GRAY);
                FontMetrics lf = g.getFontMetrics();
                g.drawString(label, cx - lf.stringWidth(label) / 2, top + plotH + 22);
                hitBoxes.add(new Rectangle(gx, top - 6, groupW, plotH + bottom));
            }
            g.dispose();
        }

        private void bar(Graphics2D g, int x, int bw, int value, int axisMax, int top, int plotH, Color c) {
            int bh = (int) Math.round(value * plotH / (double) axisMax);
            int y = top + plotH - bh;
            g.setColor(c);
            if (bh > 0) g.fillRoundRect(x, y, bw, bh + 4, 6, 6);
            g.setColor(Theme.WHITE);
            g.fillRect(x, top + plotH, bw, 6);   // flat bottom
            g.setColor(Theme.DARKER_BLUE);
            g.setFont(Theme.bold(11));
            String s = String.valueOf(value);
            FontMetrics fm = g.getFontMetrics();
            g.drawString(s, x + (bw - fm.stringWidth(s)) / 2, y - 4);
        }

        private void legend(Graphics2D g, int x, int y, Color c, String text) {
            g.setColor(c);
            g.fillRoundRect(x, y + 2, 12, 12, 4, 4);
            g.setColor(Theme.GRAY);
            g.drawString(text, x + 18, y + 12);
        }
    }
}
