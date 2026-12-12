package academy.facilities;

import academy.common.AppFrame;
import academy.common.UI;
import academy.data.DataStore;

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
        long low = DataStore.equipment.stream().filter(Facilities::isLowStock).count();
        long damaged = DataStore.equipment.stream().filter(Facilities::isDamaged).count();
        long open = Facilities.activeProblems().stream().filter(Facilities::isOpen).count();
        UI.info(this, "Role: Facilities Officer\n\n"
                + "What you can do:\n"
                + "  \u2022 Equipment Inventory - add, view, search, update and delete equipment\n"
                + "  \u2022 Facility Problems - view, filter and update problems reported by instructors\n"
                + "  \u2022 Equipment Stock Reports - filter stock, see totals per category, print and export\n\n"
                + "Right now:\n"
                + "  " + DataStore.equipment.size() + " equipment item(s), " + low + " low stock, " + damaged + " damaged\n"
                + "  " + open + " facility problem(s) still open");
    }
}