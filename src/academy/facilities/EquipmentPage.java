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
import academy.data.DataStore;
import academy.model.Equipment;

public class EquipmentPage implements Page {

    private JPanel root;

    private JTextField searchField = UI.textField(20);

    private final DefaultTableModel model =
            UI.model("Equipment ID", "Equipment Name", "Category",
                    "Quantity", "Condition", "Location");

    private JTable table;

    public EquipmentPage() {

        // Live search
        UI.onChange(searchField, this::refresh);

        // Equipment table
        table = UI.table(model);

        // Action buttons
        JButton view = UI.button("View", UI.Kind.SECONDARY);
        JButton add = UI.button("+ Add Equipment");
        JButton edit = UI.button("Update", UI.Kind.SECONDARY);
        JButton delete = UI.button("Delete", UI.Kind.DANGER);

        // Button actions
        view.addActionListener(e -> viewSelected());
        add.addActionListener(e -> addEquipment());
        edit.addActionListener(e -> updateEquipment());
        delete.addActionListener(e -> deleteEquipment());

        // Top toolbar
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);

        top.add(
            UI.toolbar(
                UI.field("Search", searchField),
                UI.field(" ", view)
            ),
            BorderLayout.WEST
        );

        top.add(
            UI.toolbar(
                UI.field(" ", add),
                UI.field(" ", edit),
                UI.field(" ", delete)
            ),
            BorderLayout.EAST
        );

        // Main content
        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setOpaque(false);

        content.add(top, BorderLayout.NORTH);
        content.add(UI.scroll(table), BorderLayout.CENTER);

        root = UI.page(
            "Equipment Inventory",
            "Add, view, search, update and delete academy equipment.",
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

        for (Equipment equipment : equipmentList) {

            String text = (equipment.getEquipmentId() + " "
                + equipment.getEquipmentName()).toLowerCase();
        if (text.contains(query)) {
            addTableRow(equipment);
            }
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

            String id = DataStore.nextEquipmentId();

            Equipment equipment = new Equipment(
                    id, name, category, quantity, condition, location
            );

            DataStore.addEquipment(equipment);

            UI.info(root, "Equipment added successfully.");

            refresh();

        } catch (NumberFormatException e) {
            UI.error(root, "Please enter a valid whole number for quantity.");
        }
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

        for (Equipment e : DataStore.equipment) {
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

            DataStore.updateEquipment(updated);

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

            DataStore.deleteEquipment(equipmentId);

            UI.info(root, "Equipment deleted successfully.");

            refresh();
        }
    }

    private void viewSelected() {
        int row = table.getSelectedRow();

        if (row == -1) {
            UI.error(root, "Please select an equipment record to view.");
            return;
        }

        String equipmentId = model.getValueAt(row, 0).toString();

        for (Equipment equipment : DataStore.equipment) {
            if (equipment.getEquipmentId().equals(equipmentId)) {

                JOptionPane.showMessageDialog(
                    root,
                    "Equipment ID: " + equipment.getEquipmentId()
                    + "\nEquipment Name: " + equipment.getEquipmentName()
                    + "\nCategory: " + equipment.getCategory()
                    + "\nQuantity: " + equipment.getQuantity()
                    + "\nCondition: " + equipment.getCondition()
                    + "\nLocation: " + equipment.getLocation(),
                    "Equipment Details",
                    JOptionPane.INFORMATION_MESSAGE
                );

                return;
            }
        }

        UI.error(root, "Equipment record not found.");
    }
}