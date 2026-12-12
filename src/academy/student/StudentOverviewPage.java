package academy.student;

import java.awt.*;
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
import academy.model.Booking;
import academy.model.ClassInfo;
import academy.model.Payment;

/** Student overview: summary cards, upcoming classes and recent payments. */
public class StudentOverviewPage implements Page {

    private final String studentId;
    private JPanel root;
    private final JLabel cUpcoming, cCompleted, cCancelled, cPaid, cRatings;
    private final DefaultTableModel upcomingModel = UI.model("Date", "Time", "Class", "Instructor", "Venue", "Status", "Payment");
    private final DefaultTableModel payModel = UI.model("Date", "Reference", "Class", "Session Date", "Amount", "Status");

    public StudentOverviewPage(StudentFrame frame, String studentId) {
        this.studentId = studentId;

        JPanel cards = UI.cardRow(5);
        cUpcoming = UI.statCard(cards, "Upcoming Classes", Theme.MAIN_BLUE);
        cCompleted = UI.statCard(cards, "Classes Completed", Theme.PRESENT);
        cCancelled = UI.statCard(cards, "Cancelled", Theme.ABSENT);
        cPaid = UI.statCard(cards, "Total Paid", Theme.MAIN_BLUE);
        cRatings = UI.statCard(cards, "Ratings Given", Theme.LATE);

        JTable upcoming = UI.table(upcomingModel);
        upcoming.getColumnModel().getColumn(5).setCellRenderer(new UI.BadgeRenderer());
        upcoming.getColumnModel().getColumn(6).setCellRenderer(new UI.BadgeRenderer());
        JScrollPane upScroll = UI.scroll(upcoming);
        upScroll.setPreferredSize(new Dimension(800, 210));
        JButton book = UI.button("Book a Class");
        book.addActionListener(e -> frame.showPage("book"));
        JPanel upBody = new JPanel(new BorderLayout(0, 10));
        upBody.setOpaque(false);
        upBody.add(upScroll, BorderLayout.CENTER);
        upBody.add(UI.toolbar(book), BorderLayout.SOUTH);

        JTable payTable = UI.table(payModel);
        payTable.getColumnModel().getColumn(5).setCellRenderer(new UI.BadgeRenderer());
        JScrollPane payScroll = UI.scroll(payTable);
        payScroll.setPreferredSize(new Dimension(800, 190));

        JPanel content = UI.stack(cards, UI.section("My Upcoming Classes", upBody), UI.section("Recent Payments", payScroll));
        JScrollPane pageScroll = new JScrollPane(content);
        pageScroll.setBorder(null);
        pageScroll.getViewport().setBackground(Theme.WHITE);
        pageScroll.getVerticalScrollBar().setUnitIncrement(16);

        root = UI.page("Overview", "Welcome back, " + DataStore.student(studentId).getName() + ". Here is a summary of your classes.", pageScroll);
    }

    @Override public JComponent getComponent() { return root; }

    @Override
    public void refresh() {
        List<Booking> mine = DataStore.bookings.stream().filter(b -> b.getStudentId().equals(studentId)).collect(Collectors.toList());
        List<Payment> pays = DataStore.payments.stream().filter(p -> p.getStudentId().equals(studentId)).collect(Collectors.toList());

        List<Booking> upcoming = mine.stream().filter(b -> b.getDisplayStatus().equals("Booked"))
                .sorted(Comparator.comparing(Booking::getSessionDate)).collect(Collectors.toList());
        cUpcoming.setText(String.valueOf(upcoming.size()));
        cCompleted.setText(String.valueOf(mine.stream().filter(b -> b.getDisplayStatus().equals("Completed")).count()));
        cCancelled.setText(String.valueOf(mine.stream().filter(b -> b.getStatus().equals("Cancelled")).count()));
        cPaid.setText(Format.rm(pays.stream().mapToDouble(Payment::getAmount).sum()));
        cRatings.setText(String.valueOf(DataStore.ratings.stream().filter(r -> r.getStudentId().equals(studentId)).count()));

        upcomingModel.setRowCount(0);
        for (Booking b : upcoming) {
            ClassInfo c = DataStore.classInfo(b.getClassId());
            upcomingModel.addRow(new Object[] { Format.date(b.getSessionDate()), Format.time(c.getTime()), c.getName(),
                    DataStore.instructor(c.getInstructorId()).getName(), c.getVenue(), "Booked", Billing.paymentStatus(b) });
        }

        payModel.setRowCount(0);
        pays.stream().sorted(Comparator.comparing(Payment::getDate).reversed()).limit(5).forEach(p ->
                payModel.addRow(new Object[] { Format.date(p.getDate()), p.getReference(), DataStore.className(p.getClassId()),
                        Billing.sessionDateOf(p) == null ? Format.month(p.getMonth()) : Format.date(Billing.sessionDateOf(p)),
                        Format.rm(p.getAmount()), p.getStatus() }));
    }
}
