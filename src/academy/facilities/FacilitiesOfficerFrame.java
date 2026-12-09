package academy.facilities;

import academy.common.AppFrame;
import academy.common.UI;

/**
 * Role 5: Facilities Officer window.
 * Pages: Overview, Equipment Inventory, Facility Problems and Equipment Stock.
 */
public class FacilitiesOfficerFrame extends AppFrame {

    public static final String OVERVIEW = "overview";
    public static final String EQUIPMENT = "equipment";
    public static final String PROBLEMS = "problems";
    public static final String STOCK = "stock";

    public FacilitiesOfficerFrame() {
        super("Facilities Officer");

        addPage(OVERVIEW, "Overview", new OverviewPage(this));
        addPage(EQUIPMENT, "Equipment Inventory", new EquipmentPage());
        addPage(PROBLEMS, "Facility Problems", new FacilityProblemsPage());
        addPage(STOCK, "Equipment Stock Reports", new EquipmentStockPage());
    }

    @Override
    protected void onProfile() {
        UI.info(this,
                "Role: Facilities Officer\n" +
                "Module: Facilities Management\n\n" +
                "Manage equipment inventory, facility problems and stock reports.");
    }
}