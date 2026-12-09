package academy.facilities;

import java.awt.BorderLayout;
import java.util.List;

import javax.swing.JButton;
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

public class EquipmentStockPage implements Page {

    private JPanel root;

    private JTextField searchField;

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

        // Search section
        searchField = new JTextField(20);

        JButton searchButton = UI.button("Search");

        JButton resetButton =
                UI.button("Reset", UI.Kind.SECONDARY);

        JPanel searchPanel = new JPanel();

        searchPanel.add(new JLabel("Search by ID or Name:"));
        searchPanel.add(searchField);
        searchPanel.add(searchButton);
        searchPanel.add(resetButton);

        // Stock table
        table = UI.table(model);

        JScrollPane scroll = UI.scroll(table);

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

        // Button actions
        searchButton.addActionListener(e -> searchStock());

        resetButton.addActionListener(e -> {
            searchField.setText("");
            refresh();
        });
    }

    @Override
    public JComponent getComponent() {
        return root;
    }

    @Override
    public void refresh() {

        model.setRowCount(0);

        List<Equipment> equipmentList =
                EquipmentManager.getEquipmentList();

        int total = 0;
        int lowStockCount = 0;

        for (Equipment e : equipmentList) {

            total += e.getQuantity();

            if (e.getQuantity() <= 5) {
                lowStockCount++;
            }

            addTableRow(e);
        }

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

    // Search equipment by ID or name.
    private void searchStock() {

        String keyword = searchField.getText().trim();

        model.setRowCount(0);

        if (keyword.isEmpty()) {
            refresh();
            return;
        }

        List<Equipment> results =
                EquipmentManager.searchEquipment(keyword);

        for (Equipment e : results) {
            addTableRow(e);
        }
    }
}