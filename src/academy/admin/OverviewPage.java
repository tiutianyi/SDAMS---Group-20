package academy.admin;

import java.awt.Dimension;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JLabel;
import javax.swing.table.DefaultTableModel;

import academy.common.Page;
import academy.common.Theme;
import academy.common.UI;
import academy.data.DataStore;
import academy.data.Format;
import academy.model.Payment;

/** Administrator dashboard with academy totals and recent payments. */
public class OverviewPage implements Page {
    private final JLabel staffCount;
    private final JLabel studentCount;
    private final JLabel classCount;
    private final JLabel revenueTotal;
    private final DefaultTableModel paymentModel =
            UI.model("Payment ID", "Student", "Class", "Date", "Amount");
    private final JPanel root;

    public OverviewPage() {
        JPanel cards = UI.cardRow(4);
        staffCount = UI.statCard(cards, "Staff Members", Theme.MAIN_BLUE);
        studentCount = UI.statCard(cards, "Students", Theme.MAIN_BLUE);
        classCount = UI.statCard(cards, "Classes", Theme.MAIN_BLUE);
        revenueTotal = UI.statCard(cards, "Total Revenue", Theme.PRESENT);

        JTable payments = UI.table(paymentModel);
        JScrollPane paymentScroll = UI.scroll(payments);
        paymentScroll.setPreferredSize(new Dimension(800, 280));

        JPanel content = UI.stack(cards, UI.section("Recent Payments", paymentScroll));
        JScrollPane pageScroll = new JScrollPane(content);
        pageScroll.setBorder(null);
        pageScroll.getViewport().setBackground(Theme.WHITE);
        pageScroll.getVerticalScrollBar().setUnitIncrement(16);
        root = UI.page("Overview", "Administrator dashboard: academy totals and recent payment activity.", pageScroll);
    }

    @Override public JComponent getComponent() { return root; }

    @Override
    public void refresh() {
        staffCount.setText(String.valueOf(DataStore.instructors.size() + DataStore.staff.size()));
        studentCount.setText(String.valueOf(DataStore.students.size()));
        classCount.setText(String.valueOf(DataStore.classes.size()));
        revenueTotal.setText(Format.rm(DataStore.payments.stream().mapToDouble(Payment::getAmount).sum()));

        paymentModel.setRowCount(0);
        List<Payment> recent = DataStore.payments.stream()
                .sorted(Comparator.comparing(Payment::getDate).thenComparing(Payment::getId).reversed())
                .limit(8)
                .collect(Collectors.toList());
        for (Payment payment : recent) {
            paymentModel.addRow(new Object[] {
                    payment.getId(),
                    DataStore.student(payment.getStudentId()).getName(),
                    DataStore.className(payment.getClassId()),
                    Format.date(payment.getDate()),
                    Format.rm(payment.getAmount())
            });
        }
    }
}
