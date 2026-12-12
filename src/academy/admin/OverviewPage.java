package academy.admin;

import java.awt.Dimension;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

import academy.common.Page;
import academy.common.Theme;
import academy.common.UI;
import academy.data.DataStore;
import academy.data.Format;
import academy.model.Payment;

/** Administrator dashboard: people in each role, classes, revenue and recent payments. */
public class OverviewPage implements Page {
    private final JLabel instructorCount;
    private final JLabel officerCount;
    private final JLabel studentCount;
    private final JLabel classCount;
    private final JLabel monthRevenue;
    private final JLabel revenueTotal;
    private final DefaultTableModel paymentModel =
            UI.model("Payment ID", "Student", "Class", "Date", "Amount", "Status");
    private final JPanel root;

    public OverviewPage() {
        JPanel people = UI.cardRow(3);
        instructorCount = UI.statCard(people, "Instructors", Theme.MAIN_BLUE);
        officerCount = UI.statCard(people, "Attendance / Facilities Officers", Theme.MAIN_BLUE);
        studentCount = UI.statCard(people, "Students", Theme.MAIN_BLUE);

        JPanel money = UI.cardRow(3);
        classCount = UI.statCard(money, "Classes", Theme.MAIN_BLUE);
        monthRevenue = UI.statCard(money, "Payments This Month", Theme.PRESENT);
        revenueTotal = UI.statCard(money, "Payments Received (after refunds)", Theme.PRESENT);

        JTable payments = UI.table(paymentModel);
        payments.getColumnModel().getColumn(5).setCellRenderer(new UI.BadgeRenderer());
        JScrollPane paymentScroll = UI.scroll(payments);
        paymentScroll.setPreferredSize(new Dimension(800, 280));

        JPanel content = UI.stack(people, money, UI.section("Recent Payments", paymentScroll));
        JScrollPane pageScroll = new JScrollPane(content);
        pageScroll.setBorder(null);
        pageScroll.getViewport().setBackground(Theme.WHITE);
        pageScroll.getVerticalScrollBar().setUnitIncrement(16);
        root = UI.page("Overview", "Administrator dashboard: people in each role, revenue and recent payments.",
                pageScroll);
    }

    @Override public JComponent getComponent() { return root; }

    @Override
    public void refresh() {
        long officers = DataStore.staff.stream()
                .filter(s -> s.getRoleCode().equals("O") || s.getRoleCode().equals("F")).count();
        instructorCount.setText(String.valueOf(DataStore.instructors.size()));
        officerCount.setText(String.valueOf(officers));
        studentCount.setText(String.valueOf(DataStore.students.size()));
        classCount.setText(String.valueOf(DataStore.classes.size()));

        // Payments recorded in the system only. The Manager's Revenue Report also includes the older
        // monthly history, so its totals are bigger. Refunds are negative records, so a plain sum is after refunds.
        YearMonth now = YearMonth.now();
        monthRevenue.setText(Format.rm(DataStore.payments.stream()
                .filter(p -> p.getDate() != null && YearMonth.from(p.getDate()).equals(now))
                .mapToDouble(Payment::getAmount).sum()));
        revenueTotal.setText(Format.rm(DataStore.payments.stream().mapToDouble(Payment::getAmount).sum()));

        paymentModel.setRowCount(0);
        List<Payment> recent = DataStore.payments.stream()
                .sorted(Comparator.comparing(Payment::getDate, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(Payment::getId).reversed())
                .limit(8)
                .collect(Collectors.toList());
        for (Payment payment : recent) {
            paymentModel.addRow(new Object[] {
                    payment.getId(),
                    DeletedStudents.nameOf(payment.getStudentId()),
                    DataStore.className(payment.getClassId()),
                    Format.date(payment.getDate()),
                    Format.rm(payment.getAmount()),
                    payment.getStatus()
            });
        }
    }
}
