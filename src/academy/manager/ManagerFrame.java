package academy.manager;

import javax.swing.SwingUtilities;

import academy.common.AppFrame;
import academy.common.UI;
import academy.data.DataStore;

/** Role 1: Manager window. */
public class ManagerFrame extends AppFrame {

    public static final String OVERVIEW = "overview";
    public static final String ADMINISTRATORS = "administrators";
    public static final String STAFF = "staff";
    public static final String REVENUE = "revenue";

    public ManagerFrame() {
        super("Manager");
        addPage(OVERVIEW, "Overview", new OverviewPage());
        addPage(ADMINISTRATORS, "Manage Administrators", new ManageAdministratorsPage());
        addPage(STAFF, "Staff Report", new StaffReportPage());
        addPage(REVENUE, "Revenue Report", new RevenueReportPage());
    }

    public static void main(String[] args) {
        DataStore.load();
        SwingUtilities.invokeLater(() -> new ManagerFrame().setVisible(true));
    }

    @Override
    protected void onProfile() {
        UI.info(this, "Role: Manager\nModule: Academy Management");
    }
}
