
package academy.instructor;

import academy.common.AppFrame;
import academy.common.UI;
import academy.data.DataStore;
import academy.model.Instructor;

public class InstructorFrame extends AppFrame {

    public static final String OVERVIEW = "overview";
    public static final String CLASS_SCHEDULE = "classSchedule";
    public static final String FACILITY_PROBLEM = "facilityProblem";
    public static final String RATINGS = "ratings";

    private final Instructor instructor;

    public InstructorFrame(Instructor instructor) {

        super("Instructor");

        this.instructor = instructor;

        // Overview Page
        addPage(
                OVERVIEW,
                "Overview",
                new InstructorOverviewPage(this, instructor)
        );

        // Manage Class Schedule Page
        addPage(
                CLASS_SCHEDULE,
                "Manage Class Schedule",
                new ManageClassSchedulePage(instructor)
        );

        // Issue Facility Problem Page
        addPage(
                FACILITY_PROBLEM,
                "Issue Facility Problem",
                new InstructorIssueFacilityProblemPage(instructor)
        );

        // View Instructor Ratings Page
        addPage(
                RATINGS,
                "View Ratings",
                new InstructorRatingsPage(instructor)
        );

        showPage(OVERVIEW);
    }

    public Instructor getInstructor() {
        return instructor;
    }

    @Override
    protected void onProfile() {

        java.time.LocalDate today = java.time.LocalDate.now();
        long classes = DataStore.classes.stream().filter(c -> c.getInstructorId().equals(instructor.getId())).count();
        long upcoming = DataStore.sessionsBetween(today, today.plusDays(30)).stream()
                .filter(s -> s.getClassInfo().getInstructorId().equals(instructor.getId()))
                .filter(s -> !CancelledSessionStore.isCancelled(s.getClassInfo().getId(), s.getDate()))
                .count();
        java.util.OptionalDouble avg = DataStore.ratings.stream()
                .filter(r -> r.getInstructorId().equals(instructor.getId())).mapToInt(r -> r.getStars()).average();
        long reports = DataStore.facilityProblems.stream()
                .filter(p -> !p.isDeleted() && p.getReportedBy().equalsIgnoreCase(instructor.getId())
                        && !"Resolved".equalsIgnoreCase(p.getStatus())).count();
        UI.info(this, "Role: Instructor\n"
                + "Instructor ID: " + instructor.getId() + "\n"
                + "Name: " + instructor.getName() + "\n"
                + "Speciality: " + instructor.getSpeciality() + "\n\n"
                + "What you can do:\n"
                + "  \u2022 Manage Class Schedule - add, edit, cancel sessions and see who booked\n"
                + "  \u2022 Issue Facility Problem - report problems and follow their status\n"
                + "  \u2022 View Ratings - see and filter feedback from your students\n\n"
                + "Right now:\n"
                + "  " + classes + " class(es), " + upcoming + " session(s) in the next 30 days\n"
                + "  Average rating: " + (avg.isPresent() ? String.format("%.1f / 5.0", avg.getAsDouble()) : "no ratings yet") + "\n"
                + "  Open facility reports: " + reports);
    }
}
