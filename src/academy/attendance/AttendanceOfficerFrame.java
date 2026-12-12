package academy.attendance;

import academy.common.AppFrame;
import academy.common.UI;

/**
 * Role 6: Attendance Officer window.
 * Pages: Overview, Manage Students, Manage Class Attendance, Attendance Records, Attendance Report.
 */
public class AttendanceOfficerFrame extends AppFrame {

    public static final String OVERVIEW = "overview";
    public static final String STUDENTS = "students";
    public static final String MANAGE = "manage";
    public static final String RECORDS = "records";
    public static final String REPORT = "report";

    private final ManageAttendancePage managePage;

    public AttendanceOfficerFrame() {
        super("Attendance Officer");
        academy.instructor.CancelledSessionStore.load();   // to know which sessions instructors cancelled
        managePage = new ManageAttendancePage();
        addPage(OVERVIEW, "Overview", new OverviewPage(this));
        addPage(STUDENTS, "Manage Students", new ManageStudentsPage());
        addPage(MANAGE, "Manage Attendance", managePage);
        addPage(RECORDS, "Attendance Records", new AttendanceRecordsPage());
        addPage(REPORT, "Attendance Report", new AttendanceReportPage());
    }

    /** Used by the Overview "Take Attendance" button. */
    void takeAttendance(String classId) {
        showPage(MANAGE);
        managePage.openTakeDialog(classId, java.time.LocalDate.now());
    }

    @Override
    protected void onProfile() {
        UI.info(this, "Role: Attendance Officer\nModule: Attendance Management\n\n"
                + "Profile settings are handled by the shared user module.");
    }
}
