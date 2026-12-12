package academy.admin;

import academy.common.AppFrame;
import academy.common.UI;
import academy.data.DataStore;

/** Role 2: administrator workspace. */
public class AdministratorFrame extends AppFrame {

    public AdministratorFrame() {
        super("Administrator");
        addPage("overview", "Overview", new OverviewPage());
        addPage("staff", "Manage Staff", new ManageStaffPage());
        addPage("students", "Manage Students", new ManageStudentsPage());
        addPage("payments", "Payment Records", new PaymentRecordsPage());
    }

    @Override
    protected void onProfile() {
        long instructors = DataStore.instructors.size();
        long officers = DataStore.staff.stream().filter(s -> s.getRoleCode().equals("O")).count();
        long facilities = DataStore.staff.stream().filter(s -> s.getRoleCode().equals("F")).count();
        UI.info(this, "Role: Administrator\n\n"
                + "What you can do:\n"
                + "  \u2022 Manage Staff - add, update, delete instructors and officers, reset their passwords\n"
                + "  \u2022 Manage Students - add, update, delete students, reset their passwords\n"
                + "  \u2022 Payment Records - search payments by student or status and view receipts\n\n"
                + "Currently in the system:\n"
                + "  " + instructors + " instructor(s), " + officers + " attendance officer(s), "
                + facilities + " facilities officer(s)\n"
                + "  " + DataStore.students.size() + " student(s), " + DataStore.classes.size() + " class(es), "
                + DataStore.payments.size() + " payment record(s)");
    }
}
