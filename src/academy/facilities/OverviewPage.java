package academy.facilities;

import java.awt.BorderLayout;
import java.awt.Dimension;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.table.DefaultTableModel;

import academy.common.Page;
import academy.common.Theme;
import academy.common.UI;

public class OverviewPage implements Page {

    private JPanel root;

    private final JLabel totalEquipment;
    private final JLabel totalQuantity;
    private final JLabel totalProblems;
    private final JLabel pendingProblems;

    private final DefaultTableModel equipmentModel =
            UI.model("Equipment ID", "Equipment Name", "Category", "Quantity", "Condition");

    public OverviewPage(FacilitiesOfficerFrame frame) {

        // Summary cards
        JPanel cards = UI.cardRow(4);

        totalEquipment = UI.statCard(cards, "Equipment Items", Theme.MAIN_BLUE);
        totalQuantity = UI.statCard(cards, "Total Quantity", Theme.MAIN_BLUE);
        totalProblems = UI.statCard(cards, "Facility Problems", Theme.MAIN_BLUE);
        pendingProblems = UI.statCard(cards, "Pending Problems", Theme.ABSENT);

        // Equipment table
        javax.swing.JTable equipmentTable = UI.table(equipmentModel);

        JScrollPane tableScroll = UI.scroll(equipmentTable);
        tableScroll.setPreferredSize(new Dimension(800, 250));

        JPanel tableBody = new JPanel(new BorderLayout());
        tableBody.setOpaque(false);
        tableBody.add(tableScroll, BorderLayout.CENTER);

        // Page layout
        JPanel content = UI.stack(
                cards,
                UI.section("Equipment Inventory Overview", tableBody)
        );

        JScrollPane pageScroll = new JScrollPane(content);
        pageScroll.setBorder(null);
        pageScroll.getViewport().setBackground(Theme.WHITE);
        pageScroll.getVerticalScrollBar().setUnitIncrement(16);

        root = UI.page(
                "Overview",
                "Welcome back, Facilities Officer. Here is your facilities summary.",
                pageScroll
        );
    }

    @Override
    public JComponent getComponent() {
        return root;
    }

    @Override
    public void refresh() {

        // These values will be connected to the equipment and problem data later.
        totalEquipment.setText(String.valueOf(EquipmentManager.getEquipmentList().size()));

        int quantity = 0;

        equipmentModel.setRowCount(0);

        for (Equipment e : EquipmentManager.getEquipmentList()) {

            quantity += e.getQuantity();

            equipmentModel.addRow(new Object[] {
                    e.getEquipmentId(),
                    e.getEquipmentName(),
                    e.getCategory(),
                    e.getQuantity(),
                    e.getCondition()
            });
        }

        totalQuantity.setText(String.valueOf(quantity));

        totalProblems.setText(String.valueOf(FacilityProblemManager.getProblemList().size()));

        long pending = FacilityProblemManager.getProblemList().stream()
                .filter(p -> p.getStatus().equalsIgnoreCase("Pending"))
                .count();

        pendingProblems.setText(String.valueOf(pending));
    }
}