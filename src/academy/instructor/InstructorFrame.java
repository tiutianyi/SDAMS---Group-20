
package academy.instructor;

import academy.common.AppFrame;
import academy.common.UI;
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

        UI.info(
                this,
                "Role: Instructor\n"
                + "Instructor ID: " + instructor.getId() + "\n"
                + "Name: " + instructor.getName() + "\n"
                + "Speciality: " + instructor.getSpeciality()
        );
    }
}
