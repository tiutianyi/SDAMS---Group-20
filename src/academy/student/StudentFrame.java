package academy.student;

import java.util.stream.Collectors;

import academy.common.AppFrame;
import academy.common.UI;
import academy.data.DataStore;
import academy.data.Format;
import academy.model.ClassInfo;
import academy.model.Student;

/**
 * Role 3: Student window.
 * Pages: Overview, Book Classes, Manage Payment, Instructor Rating.
 */
public class StudentFrame extends AppFrame {

    private final String studentId;

    public StudentFrame(String studentId) {
        super("Student: " + DataStore.student(studentId).getName());
        this.studentId = studentId;
        // sessions cancelled by an instructor: cancel and refund the bookings before showing any page
        academy.instructor.CancelledSessionStore.load();
        java.util.List<academy.model.Booking> refunded = Billing.processInstructorCancellations(studentId);

        addPage("overview", "Overview", new StudentOverviewPage(this, studentId));
        addPage("book", "Book Classes", new BookClassesPage(studentId));
        addPage("payment", "Manage Payment", new PaymentPage(studentId));
        addPage("rating", "Instructor Rating", new InstructorRatingPage(studentId));
        addPage("stats", "Monthly Statistics", new MonthlyStatisticsPage(studentId));

        if (!refunded.isEmpty()) {
            StringBuilder msg = new StringBuilder("The instructor cancelled these classes. Your payments were refunded:\n\n");
            for (academy.model.Booking b : refunded) {
                msg.append("- ").append(DataStore.className(b.getClassId())).append(" on ")
                   .append(Format.date(b.getSessionDate())).append(" (").append(Format.rm(Billing.priceOf(b))).append(")\n")
                   .append("   Reason: ").append(Billing.instructorCancelReason(b.getClassId(), b.getSessionDate())).append("\n");
            }
            javax.swing.SwingUtilities.invokeLater(() -> UI.info(this, msg.toString()));
        }
    }

    @Override
    protected void onProfile() {
        Student s = DataStore.student(studentId);
        String classes = DataStore.classes.stream().filter(c -> c.isEnrolled(studentId))
                .map(ClassInfo::getName).collect(Collectors.joining(", "));
        UI.info(this, "Student ID: " + s.getId() + "\nName: " + s.getName()
                + "\nPhone: " + Format.orDash(s.getPhone()) + "\nEmail: " + Format.orDash(s.getEmail())
                + "\nEnrolled classes: " + Format.orDash(classes));
    }
}
