package academy.facilities;

import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

import academy.common.Page;
import academy.common.Theme;
import academy.common.UI;
import academy.data.DataStore;
import academy.model.Equipment;

/** Equipment Inventory: add, view, search, update and delete equipment. */
public class EquipmentPage implements Page {

    private final JPanel root;
    private final JTextField searchField = UI.textField(22);
    private final DefaultTableModel model = UI.model("Equipment ID", "Equipment Name", "Category",
            "Quantity", "Condition", "Location", "Stock");
    private final JTable table = UI.table(model);
    private final List<Equipment> shown = new ArrayList<>();
    private final JLabel countLabel = UI.subtitle(" ");

    public EquipmentPage() {
        UI.onChange(searchField, this::refresh);
        table.getColumnModel().getColumn(4).setCellRenderer(new UI.BadgeRenderer());
        table.getColumnModel().getColumn(6).setCellRenderer(new UI.BadgeRenderer());
        UI.setColumnWidths(table, 95, 190, 160, 75, 100, 140, 100);
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { if (e.getClickCount() == 2) viewSelected(); }
        });

        JButton view = UI.button("View", UI.Kind.SECONDARY);
        JButton add = UI.button("+ Add Equipment");
        JButton edit = UI.button("Update", UI.Kind.SECONDARY);
        JButton delete = UI.button("Delete", UI.Kind.DANGER);
        view.addActionListener(e -> viewSelected());
        add.addActionListener(e -> openForm(null));
        edit.addActionListener(e -> { Equipment sel = selected(); if (sel != null) openForm(sel); });
        delete.addActionListener(e -> deleteEquipment());

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(UI.toolbar(UI.field("Search (ID, name, category, location, condition)", searchField),
                UI.field(" ", view)), BorderLayout.WEST);
        top.add(UI.toolbar(UI.field(" ", add), UI.field(" ", edit), UI.field(" ", delete)), BorderLayout.EAST);

        JPanel north = new JPanel(new BorderLayout(0, 8));
        north.setOpaque(false);
        north.add(top, BorderLayout.NORTH);
        north.add(countLabel, BorderLayout.SOUTH);

        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setOpaque(false);
        content.add(north, BorderLayout.NORTH);
        content.add(UI.scroll(table), BorderLayout.CENTER);
        content.add(UI.subtitle("Low Stock = quantity of " + Facilities.LOW_STOCK
                + " or less. Damaged and low-stock items should be repaired or restocked."), BorderLayout.SOUTH);

        root = UI.page("Equipment Inventory", "Add, view, search, update and delete academy equipment.", content);
    }

    @Override public JComponent getComponent() { return root; }

    @Override
    public void refresh() {
        String query = searchField.getText().trim().toLowerCase();
        model.setRowCount(0);
        shown.clear();
        int attention = 0;
        for (Equipment e : DataStore.equipment) {
            String text = (e.getEquipmentId() + " " + e.getEquipmentName() + " " + e.getCategory() + " "
                    + e.getLocation() + " " + e.getCondition() + " " + Facilities.stockStatus(e)).toLowerCase();
            if (!query.isEmpty() && !text.contains(query)) continue;
            shown.add(e);
            if (Facilities.needsAttention(e)) attention++;
            model.addRow(new Object[] { e.getEquipmentId(), e.getEquipmentName(), e.getCategory(), e.getQuantity(),
                    e.getCondition(), e.getLocation(), Facilities.isLowStock(e) ? "Low Stock" : "OK" });
        }
        countLabel.setText("Showing " + shown.size() + " of " + DataStore.equipment.size() + " items"
                + (attention > 0 ? "   |   " + attention + " need attention (low stock or damaged)" : ""));
    }

    private Equipment selected() {
        int row = table.getSelectedRow();
        if (row < 0) { UI.error(root, "Please select an equipment record first."); return null; }
        return shown.get(table.convertRowIndexToModel(row));
    }

    /* ---------------- Add / Update (same form) ---------------- */

    private void openForm(Equipment existing) {
        boolean editing = existing != null;
        String id = editing ? existing.getEquipmentId() : DataStore.nextEquipmentId();

        JTextField idField = UI.textField(18);
        idField.setText(id);
        idField.setEditable(false);
        idField.setBackground(Theme.ROW_HOVER);
        JTextField nameField = UI.textField(18);
        JComboBox<String> categoryBox = UI.combo();
        Facilities.categories().forEach(categoryBox::addItem);
        JTextField quantityField = UI.textField(18);
        JComboBox<String> conditionBox = UI.combo();
        for (String c : Facilities.CONDITIONS) conditionBox.addItem(c);
        JComboBox<String> locationBox = UI.combo();
        Facilities.locations().forEach(locationBox::addItem);
        if (editing) {
            nameField.setText(existing.getEquipmentName());
            categoryBox.setSelectedItem(existing.getCategory());
            quantityField.setText(String.valueOf(existing.getQuantity()));
            conditionBox.setSelectedItem(existing.getCondition());
            locationBox.setSelectedItem(existing.getLocation());
        }

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(5, 0, 5, 12);
        g.weightx = 1;
        g.gridy = 0; g.gridx = 0; form.add(UI.field("Equipment ID (auto)", idField), g);
        g.gridx = 1; form.add(UI.field("Equipment Name *", nameField), g);
        g.gridy = 1; g.gridx = 0; form.add(UI.field("Category", categoryBox), g);
        g.gridx = 1; form.add(UI.field("Quantity *", quantityField), g);
        g.gridy = 2; g.gridx = 0; form.add(UI.field("Condition", conditionBox), g);
        g.gridx = 1; form.add(UI.field("Location", locationBox), g);
        g.gridy = 3; g.gridx = 0; g.gridwidth = 2;
        form.add(UI.subtitle("* required. Quantity must be a whole number from 0 to 9999."), g);

        JButton cancel = UI.button("Cancel", UI.Kind.SECONDARY);
        JButton save = UI.button(editing ? "Save Changes" : "Add Equipment");
        JDialog d = UI.dialog(root, editing ? "Update Equipment" : "Add Equipment", form, cancel, save);
        cancel.addActionListener(e -> d.dispose());
        save.addActionListener(e -> {
            String name = nameField.getText().trim().replaceAll("\\s+", " ");
            String category = String.valueOf(categoryBox.getSelectedItem());
            String condition = String.valueOf(conditionBox.getSelectedItem());
            String location = String.valueOf(locationBox.getSelectedItem());
            String qtyText = quantityField.getText().trim();
            if (name.isEmpty()) { UI.error(d, "Please enter the equipment name."); return; }
            if (name.length() > 40) { UI.error(d, "Equipment name is too long (max 40 characters)."); return; }
            if (!qtyText.matches("\\d{1,4}")) { UI.error(d, "Quantity must be a whole number from 0 to 9999."); return; }
            int quantity = Integer.parseInt(qtyText);

            boolean duplicate = DataStore.equipment.stream().anyMatch(x -> !x.getEquipmentId().equals(id)
                    && x.getEquipmentName().equalsIgnoreCase(name) && x.getLocation().equalsIgnoreCase(location));
            if (duplicate && !UI.confirm(d, "\"" + name + "\" is already recorded in " + location + ".\n\n"
                    + "It is usually better to update the quantity of the existing record.\nSave anyway?")) return;

            Equipment item = new Equipment(id, name, category, quantity, condition, location);
            if (editing) DataStore.updateEquipment(item);
            else DataStore.addEquipment(item);
            d.dispose();
            refresh();
            String warn = Facilities.needsAttention(item)
                    ? "\n\nNote: this item is " + Facilities.stockStatus(item).toLowerCase() + "." : "";
            UI.info(root, (editing ? "Equipment updated successfully." : "Equipment " + id + " added successfully.") + warn);
        });
        d.setVisible(true);
    }

    /* ---------------- Delete ---------------- */

    private void deleteEquipment() {
        Equipment e = selected();
        if (e == null) return;
        if (!UI.confirm(root, "Delete " + e.getEquipmentName() + " (" + e.getEquipmentId() + ")?\n\n"
                + "This removes the record from the inventory.")) return;
        DataStore.deleteEquipment(e.getEquipmentId());
        refresh();
        UI.info(root, "Equipment deleted successfully.");
    }

    /* ---------------- View ---------------- */

    private void viewSelected() {
        Equipment e = selected();
        if (e == null) return;
        JPanel body = UI.details(
                "Equipment ID", e.getEquipmentId(),
                "Equipment Name", e.getEquipmentName(),
                "Category", e.getCategory(),
                "Quantity", String.valueOf(e.getQuantity()),
                "Condition", e.getCondition(),
                "Location", e.getLocation(),
                "Stock Status", Facilities.stockStatus(e));
        JButton close = UI.button("Close", UI.Kind.SECONDARY);
        JDialog d = UI.dialog(root, "Equipment Details", body, close);
        close.addActionListener(x -> d.dispose());
        d.setVisible(true);
    }
}
