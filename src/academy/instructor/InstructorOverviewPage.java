package academy.instructor;

import java.awt.Dimension;
import java.time.LocalDate;
import java.time.LocalDateTime;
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
import academy.model.ClassInfo;
import academy.model.Instructor;
import academy.model.Rating;
import academy.model.Session;

/** Instructor dashboard: summary cards, today's classes, upcoming classes and the latest ratings. */
public class InstructorOverviewPage implements Page {

    private final Instructor instructor;
    private final JPanel root;

    private final JLabel classValue, studentValue, sessionValue, ratingValue;
    private final JLabel todayNote = UI.subtitle(" ");

    private final DefaultTableModel todayModel = UI.model("Time", "Class Name", "Venue", "Bookings", "Status");
    private final DefaultTableModel model = UI.model("Date", "Time", "Class Name", "Venue", "Bookings");
    private final DefaultTableModel ratingModel = UI.model("Date", "Student", "Class", "Rating", "Comment");
    private final JTable table = UI.table(model);

    public InstructorOverviewPage(InstructorFrame frame, Instructor instructor) {
        this.instructor = instructor;

        JPanel cards = UI.cardRow(4);
        classValue = UI.statCard(cards, "My Classes", Theme.MAIN_BLUE);
        studentValue = UI.statCard(cards, "Students Booked (next 30 days)", Theme.PRESENT);
        sessionValue = UI.statCard(cards, "Upcoming Sessions", Theme.LATE);
        ratingValue = UI.statCard(cards, "Average Rating", Theme.DARK_BLUE);

        JTable todayTable = UI.table(todayModel);
        todayTable.getColumnModel().getColumn(4).setCellRenderer(new UI.BadgeRenderer());
        UI.setColumnWidths(todayTable, 100, 240, 130, 100, 120);
        JScrollPane todayScroll = UI.scroll(todayTable);
        todayScroll.setPreferredSize(new Dimension(800, 120));
        JPanel todayBody = new JPanel(new java.awt.BorderLayout(0, 8));
        todayBody.setOpaque(false);
        todayBody.add(todayScroll, java.awt.BorderLayout.CENTER);
        todayBody.add(todayNote, java.awt.BorderLayout.SOUTH);

        UI.setColumnWidths(table, 110, 100, 220, 120, 110);
        JScrollPane upcomingScroll = UI.scroll(table);
        upcomingScroll.setPreferredSize(new Dimension(800, 230));

        JTable ratingTable = UI.table(ratingModel);
        UI.setColumnWidths(ratingTable, 100, 170, 170, 90, 330);
        JScrollPane ratingScroll = UI.scroll(ratingTable);
        ratingScroll.setPreferredSize(new Dimension(800, 140));

        JPanel content = UI.stack(cards,
                UI.section("Today's Classes", todayBody),
                UI.section("Upcoming Classes (next 30 days)", upcomingScroll),
                UI.section("Latest Ratings", ratingScroll));
        JScrollPane pageScroll = new JScrollPane(content);
        pageScroll.setBorder(null);
        pageScroll.getViewport().setBackground(Theme.WHITE);
        pageScroll.getVerticalScrollBar().setUnitIncrement(16);

        root = UI.page("Welcome, " + instructor.getName(), "Here is your instructor dashboard overview.", pageScroll);
    }

    @Override public JComponent getComponent() { return root; }

    private boolean mine(ClassInfo c) { return c.getInstructorId().equals(instructor.getId()); }

    private static LocalDateTime end(Session s) {
        ClassInfo c = s.getClassInfo();
        return s.getDate().atTime(c.getTime()).plusMinutes(c.getDurationMinutes());
    }

    @Override
    public void refresh() {
        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();

        List<ClassInfo> myClasses = DataStore.classes.stream().filter(this::mine).collect(Collectors.toList());

        // upcoming = not cancelled and not finished yet (today's classes that are over are left out)
        List<Session> upcoming = DataStore.sessionsBetween(today, today.plusDays(30)).stream()
                .filter(s -> mine(s.getClassInfo()))
                .filter(s -> !CancelledSessionStore.isCancelled(s.getClassInfo().getId(), s.getDate()))
                .filter(s -> end(s).isAfter(now))
                .collect(Collectors.toList());
        int booked = upcoming.stream().mapToInt(Session::getBookedCount).sum();

        List<Rating> myRatings = DataStore.ratings.stream()
                .filter(r -> r.getInstructorId().equals(instructor.getId()))
                .sorted(Comparator.comparing(Rating::getDate).thenComparing(Rating::getId).reversed())
                .collect(Collectors.toList());
        double average = myRatings.stream().mapToInt(Rating::getStars).average().orElse(0);

        classValue.setText(String.valueOf(myClasses.size()));
        studentValue.setText(String.valueOf(booked));
        sessionValue.setText(String.valueOf(upcoming.size()));
        ratingValue.setText(myRatings.isEmpty() ? "-" : String.format("%.1f / 5.0", average));

        /* today */
        todayModel.setRowCount(0);
        List<Session> todays = DataStore.sessionsBetween(today, today).stream()
                .filter(s -> mine(s.getClassInfo())).collect(Collectors.toList());
        for (Session s : todays) {
            ClassInfo c = s.getClassInfo();
            LocalDateTime start = s.getDate().atTime(c.getTime());
            String status = CancelledSessionStore.isCancelled(c.getId(), s.getDate()) ? "Cancelled"
                    : now.isBefore(start) ? "Upcoming"
                    : now.isBefore(end(s)) ? "In Progress" : "Completed";
            todayModel.addRow(new Object[] { Format.time(c.getTime()), c.getName(), c.getVenue(),
                    s.getBookedCount() + " / " + c.getCapacity(), status });
        }
        todayNote.setText(todays.isEmpty() ? "You have no classes today." : "You have " + todays.size()
                + " class(es) today. Open Manage Class Schedule to see who booked.");

        /* upcoming */
        model.setRowCount(0);
        for (Session session : upcoming) {
            ClassInfo c = session.getClassInfo();
            model.addRow(new Object[] { Format.date(session.getDate()), Format.time(c.getTime()), c.getName(),
                    c.getVenue(), session.getBookedCount() + " / " + c.getCapacity() });
        }

        /* latest ratings */
        ratingModel.setRowCount(0);
        for (Rating r : myRatings.stream().limit(3).collect(Collectors.toList())) {
            ratingModel.addRow(new Object[] { Format.date(r.getDate()), DataStore.student(r.getStudentId()).getName(),
                    DataStore.className(r.getClassId()), stars(r.getStars()), Format.orDash(r.getComment()) });
        }
        if (myRatings.isEmpty()) ratingModel.addRow(new Object[] { "-", "No ratings yet", "", "", "" });
    }

    private static String stars(int n) {
        return n + " / 5";
    }
}
