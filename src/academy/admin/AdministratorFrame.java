    package academy.admin;

import academy.common.AppFrame;
import academy.common.UI;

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
        UI.info(this, "Role: Administrator\n\nManage academy staff, students and payment records.");
    }
}
