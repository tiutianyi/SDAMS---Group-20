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
        addPage("overview", "Overview", new StudentOverviewPage(this, studentId));
        addPage("book", "Book Classes", new BookClassesPage(studentId));
        addPage("payment", "Manage Payment", new PaymentPage(studentId));
        addPage("rating", "Instructor Rating", new InstructorRatingPage(studentId));
        addPage("stats", "Monthly Statistics", new MonthlyStatisticsPage(studentId));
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
