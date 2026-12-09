package academy.facilities;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

import academy.common.Page;
import academy.common.Theme;
import academy.common.UI;

public class EquipmentPage implements Page {

    private JPanel root;

    private JTextField searchField;

    private final DefaultTableModel model =
            UI.model("Equipment ID", "Equipment Name", "Category",
                    "Quantity", "Condition", "Location");

    private JTable table;

    public EquipmentPage() {

        // Search field
        searchField = new JTextField(20);

        JButton searchButton = UI.button("Search");
        JButton resetButton = UI.button("Reset", UI.Kind.SECONDARY);

        JPanel searchPanel = new JPanel();
        searchPanel.add(new JLabel("Search Equipment:"));
        searchPanel.add(searchField);
        searchPanel.add(searchButton);
        searchPanel.add(resetButton);

        // Equipment table
        table = UI.table(model);

        JScrollPane scroll = UI.scroll(table);

        // Action buttons
        JButton addButton = UI.button("Add Equipment");
        JButton updateButton = UI.button("Update Equipment");
        JButton deleteButton = UI.button("Delete Equipment");

        JPanel buttonPanel = new JPanel();
        buttonPanel.add(addButton);
        buttonPanel.add(updateButton);
        buttonPanel.add(deleteButton);

        JPanel content = new JPanel(new BorderLayout(10, 10));
        content.setBackground(Theme.WHITE);
        content.add(searchPanel, BorderLayout.NORTH);
        content.add(scroll, BorderLayout.CENTER);
        content.add(buttonPanel, BorderLayout.SOUTH);

        root = UI.page(
                "Equipment Inventory",
                "Add, view, search, update and delete academy equipment.",
                content
        );

        // Button actions
        addButton.addActionListener(e -> addEquipment());

        updateButton.addActionListener(e -> updateEquipment());

        deleteButton.addActionListener(e -> deleteEquipment());

        searchButton.addActionListener(e -> searchEquipment());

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

        for (Equipment equipment : equipmentList) {
            addTableRow(equipment);
        }
    }

    // Display one equipment record in the table.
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
    private void searchEquipment() {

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

    // Add new equipment.
    private void addEquipment() {

        JTextField nameField = new JTextField();
        JComboBox<String> categoryField = new JComboBox<>(
        new String[] {
                "Training Mats",
                "Protective Gear",
                "Striking Equipment",
                "Training Uniforms",
                "Training Accessories",
                "Fitness Equipment"
        });
        JTextField quantityField = new JTextField();
        JComboBox<String> conditionBox = new JComboBox<>(
                new String[] {"Good", "Fair", "Damaged"});
        JComboBox<String> locationField = new JComboBox<>(
        new String[] {
                "Training Room A",
                "Training Room B",
                "Training Room C",
                "Training Room D"
        });

        JPanel panel = new JPanel(new GridLayout(0, 2, 8, 8));

        panel.add(new JLabel("Equipment Name:"));
        panel.add(nameField);

        panel.add(new JLabel("Category:"));
        panel.add(categoryField);

        panel.add(new JLabel("Quantity:"));
        panel.add(quantityField);

        panel.add(new JLabel("Condition:"));
        panel.add(conditionBox);

        panel.add(new JLabel("Location:"));
        panel.add(locationField);

        int result = JOptionPane.showConfirmDialog(
                root,
                panel,
                "Add Equipment",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );

        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        String name = nameField.getText().trim();
        String category = (String) categoryField.getSelectedItem();
        String quantityText = quantityField.getText().trim();
        String condition = (String) conditionBox.getSelectedItem();
        String location = (String) locationField.getSelectedItem();

        if (name.isEmpty() || category.isEmpty()
                || quantityText.isEmpty() || location.isEmpty()) {

            UI.error(root, "Please fill in all fields.");
            return;
        }

        try {

            int quantity = Integer.parseInt(quantityText);

            if (quantity < 0) {
                UI.error(root, "Quantity cannot be negative.");
                return;
            }

            String id = generateEquipmentId();

            Equipment equipment = new Equipment(
                    id, name, category, quantity, condition, location
            );

            EquipmentManager.addEquipment(equipment);

            UI.info(root, "Equipment added successfully.");

            refresh();

        } catch (NumberFormatException e) {
            UI.error(root, "Please enter a valid whole number for quantity.");
        }
    }

    // Generate equipment IDs such as EQ001, EQ002.
    private String generateEquipmentId() {

        int highest = 0;

        for (Equipment e : EquipmentManager.getEquipmentList()) {

            try {
                String number = e.getEquipmentId().substring(2);
                highest = Math.max(highest, Integer.parseInt(number));

            } catch (Exception ignored) {
            }
        }

        return String.format("EQ%03d", highest + 1);
    }

    // Update selected equipment.
    private void updateEquipment() {

        int selectedRow = table.getSelectedRow();

        if (selectedRow < 0) {
            UI.error(root, "Please select an equipment record first.");
            return;
        }

        String equipmentId = (String) model.getValueAt(selectedRow, 0);

        Equipment selected = null;

        for (Equipment e : EquipmentManager.getEquipmentList()) {
            if (e.getEquipmentId().equals(equipmentId)) {
                selected = e;
                break;
            }
        }

        if (selected == null) {
            return;
        }

        JTextField nameField = new JTextField(selected.getEquipmentName());
        JTextField categoryField = new JTextField(selected.getCategory());
        JTextField quantityField =
                new JTextField(String.valueOf(selected.getQuantity()));

        JComboBox<String> conditionBox = new JComboBox<>(
                new String[] {"Good", "Fair", "Damaged"});

        conditionBox.setSelectedItem(selected.getCondition());

        JTextField locationField = new JTextField(selected.getLocation());

        JPanel panel = new JPanel(new GridLayout(0, 2, 8, 8));

        panel.add(new JLabel("Equipment Name:"));
        panel.add(nameField);

        panel.add(new JLabel("Category:"));
        panel.add(categoryField);

        panel.add(new JLabel("Quantity:"));
        panel.add(quantityField);

        panel.add(new JLabel("Condition:"));
        panel.add(conditionBox);

        panel.add(new JLabel("Location:"));
        panel.add(locationField);

        int result = JOptionPane.showConfirmDialog(
                root,
                panel,
                "Update Equipment",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );

        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        String name = nameField.getText().trim();
        String category = categoryField.getText().trim();
        String quantityText = quantityField.getText().trim();
        String condition = (String) conditionBox.getSelectedItem();
        String location = locationField.getText().trim();

        if (name.isEmpty() || category.isEmpty()
                || quantityText.isEmpty() || location.isEmpty()) {

            UI.error(root, "Please fill in all fields.");
            return;
        }

        try {

            int quantity = Integer.parseInt(quantityText);

            if (quantity < 0) {
                UI.error(root, "Quantity cannot be negative.");
                return;
            }

            Equipment updated = new Equipment(
                    equipmentId,
                    name,
                    category,
                    quantity,
                    condition,
                    location
            );

            EquipmentManager.updateEquipment(updated);

            UI.info(root, "Equipment updated successfully.");

            refresh();

        } catch (NumberFormatException e) {
            UI.error(root, "Please enter a valid whole number for quantity.");
        }
    }

    // Delete selected equipment.
    private void deleteEquipment() {

        int selectedRow = table.getSelectedRow();

        if (selectedRow < 0) {
            UI.error(root, "Please select an equipment record first.");
            return;
        }

        String equipmentId = (String) model.getValueAt(selectedRow, 0);

        int confirm = JOptionPane.showConfirmDialog(
                root,
                "Are you sure you want to delete equipment "
                        + equipmentId + "?",
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION
        );

        if (confirm == JOptionPane.YES_OPTION) {

            EquipmentManager.deleteEquipment(equipmentId);

            UI.info(root, "Equipment deleted successfully.");

            refresh();
        }
    }
}