package academy.facilities;

import academy.data.DataStore;
import java.util.List;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

import academy.common.Page;
import academy.common.Theme;
import academy.common.UI;
import academy.model.Equipment;

public class EquipmentStockPage implements Page {

    private JPanel root;

    private JTextField searchField = UI.textField(20);

    private final JLabel totalStock;
    private final JLabel lowStock;

    private final DefaultTableModel model =
            UI.model("Equipment ID", "Equipment Name",
                    "Category", "Quantity", "Condition", "Location");

    private JTable table;

    public EquipmentStockPage() {

        // Summary cards
        JPanel cards = UI.cardRow(2);

        totalStock = UI.statCard(
                cards, "Total Equipment Quantity", Theme.MAIN_BLUE);

        lowStock = UI.statCard(
                cards, "Low Stock Items", Theme.ABSENT);

        // Live search
        UI.onChange(searchField, this::refresh);

        // Stock table
        table = UI.table(model);

        JScrollPane scroll = UI.scroll(table);

        // Search toolbar
        JPanel searchPanel = UI.toolbar(
            UI.field("Search by ID or Name", searchField)
        );

        // Main layout
        JPanel content = UI.stack(
                cards,
                UI.section("Equipment Stock Information", searchPanel),
                UI.section("Stock Records", scroll)
        );

        root = UI.page(
                "Equipment Stock Reports",
                "View, search and filter academy equipment stock information.",
                content
        );
    }

    @Override
    public JComponent getComponent() {
        return root;
    }

    @Override
    public void refresh() {

        String query = searchField.getText().trim().toLowerCase();

        model.setRowCount(0);

        List<Equipment> equipmentList = DataStore.equipment;

        int total = 0;
        int lowStockCount = 0;

        for (Equipment e : equipmentList) {

            // Calculate overall stock, regardless of search.
            total += e.getQuantity();

            if (e.getQuantity() <= 5) {
                lowStockCount++;
            }

            // Search by equipment ID or equipment name.
            String text = (
                    e.getEquipmentId() + " " +
                    e.getEquipmentName()
            ).toLowerCase();

            if (text.contains(query)) {
                addTableRow(e);
            }
        }

        // Update summary cards.
        totalStock.setText(String.valueOf(total));
        lowStock.setText(String.valueOf(lowStockCount));
    }

    // Add equipment information to the table.
    private void addTableRow(Equipment e) {

        model.addRow(new Object[] {
                e.getEquipmentId(),
                e.getEquipmentName(),
                e.getCategory(),
                e.getQuantity(),
                e.getCondition(),
                e.getLocation()
        });
    }

}