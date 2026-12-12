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

    /** Used by the Overview "Take Attendance" buttons. */
    void takeAttendance(String classId, java.time.LocalDate date) {
        showPage(MANAGE);
        managePage.openTakeDialog(classId, date);
        showPage(OVERVIEW);   // back to the overview so its lists update after saving
    }

    @Override
    protected void onProfile() {
        long pending = AttendanceSessions.pending().size();
        UI.info(this, "Role: Attendance Officer\n\n"
                + "What you can do:\n"
                + "  \u2022 Manage Students - add, update, view and search students\n"
                + "  \u2022 Manage Attendance - take and update attendance for each class session\n"
                + "     (only students who booked that session are listed)\n"
                + "  \u2022 Attendance Records - search and filter every record\n"
                + "  \u2022 Attendance Report - totals per student, low attendance warning, print and export\n\n"
                + "Today: " + AttendanceSessions.today().size() + " class(es) scheduled\n"
                + "Sessions still missing attendance: " + pending);
    }
}
