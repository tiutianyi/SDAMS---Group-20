
package academy.instructor;

import java.awt.BorderLayout;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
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

public class InstructorOverviewPage implements Page {

    private final Instructor instructor;
    private JPanel root;

    // Dashboard summary values
    private JLabel classValue;
    private JLabel studentValue;
    private JLabel sessionValue;
    private JLabel ratingValue;

    // Upcoming classes table
    private final DefaultTableModel model = UI.model(
            "Date", "Time", "Class Name", "Venue", "Bookings"
    );

    private final JTable table = UI.table(model);

    public InstructorOverviewPage(InstructorFrame frame, Instructor instructor) {
        this.instructor = instructor;

        // Summary cards
        JPanel cards = UI.cardRow(4);

        classValue = UI.statCard(
                cards, "My Classes", Theme.MAIN_BLUE
        );

        studentValue = UI.statCard(
                cards, "Total Students", Theme.PRESENT
        );

        sessionValue = UI.statCard(
                cards, "Upcoming Sessions", Theme.LATE
        );

        ratingValue = UI.statCard(
                cards, "Average Rating", Theme.DARK_BLUE
        );

        // Main content
        JPanel body = new JPanel(new BorderLayout(0, 16));
        body.setOpaque(false);

        body.add(cards, BorderLayout.NORTH);

        body.add(
                UI.section("Upcoming Classes", UI.scroll(table)),
                BorderLayout.CENTER
        );

        // Page heading
        root = UI.page(
                "Welcome, " + instructor.getName(),
                "Here is your instructor dashboard overview.",
                body
        );

        UI.setColumnWidths(table, 110, 100, 220, 120, 110);
    }

    @Override
    public JComponent getComponent() {
        return root;
    }

    @Override
    public void refresh() {

        // 1. Get classes belonging to this instructor.
        List<ClassInfo> myClasses = DataStore.classes.stream()
                .filter(c -> c.getInstructorId().equals(instructor.getId()))
                .collect(Collectors.toList());

        // 2. Calculate total enrolled students.
        int totalStudents = myClasses.stream()
                .mapToInt(c -> c.getStudentIds().size())
                .sum();

        // 3. Get upcoming sessions within the next 30 days.
        LocalDate today = LocalDate.now();

        List<Session> upcoming = DataStore.sessionsBetween(
                today, today.plusDays(30)
        ).stream()
                .filter(s -> s.getClassInfo().getInstructorId()
                        .equals(instructor.getId()))
                // FIX: sessions the instructor cancelled are not upcoming classes
                .filter(s -> !CancelledSessionStore.isCancelled(s.getClassInfo().getId(), s.getDate()))
                .collect(Collectors.toList());

        // 4. Calculate average instructor rating.
        List<Rating> myRatings = DataStore.ratings.stream()
                .filter(r -> r.getInstructorId().equals(instructor.getId()))
                .collect(Collectors.toList());

        double average = myRatings.stream()
                .mapToInt(Rating::getStars)
                .average()
                .orElse(0);

        // 5. Update dashboard summary cards.
        classValue.setText(String.valueOf(myClasses.size()));

        studentValue.setText(String.valueOf(totalStudents));

        sessionValue.setText(String.valueOf(upcoming.size()));

        ratingValue.setText(
                myRatings.isEmpty()
                        ? "-"
                        : String.format("%.1f / 5.0", average)
        );

        // 6. Update upcoming classes table.
        model.setRowCount(0);

        for (Session session : upcoming) {

            ClassInfo c = session.getClassInfo();

            model.addRow(new Object[] {
                    Format.date(session.getDate()),
                    Format.time(c.getTime()),
                    c.getName(),
                    c.getVenue(),
                    session.getBookedCount() + " / " + c.getCapacity()
            });
        }
    }
}
