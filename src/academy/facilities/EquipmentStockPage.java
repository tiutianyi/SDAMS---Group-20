package academy.facilities;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.print.PrinterException;
import java.text.MessageFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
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
import academy.data.DataStore;
import academy.model.Equipment;

/** Equipment Stock Reports: view, search and filter stock, with a summary per category, print and export. */
public class EquipmentStockPage implements Page {

    private static final String ALL_CATEGORIES = "All Categories", ALL_CONDITIONS = "All Conditions",
            ALL_LOCATIONS = "All Locations";

    private final JPanel root;
    private final JTextField searchField = UI.textField(16);
    private final JComboBox<String> categoryFilter = UI.combo(), conditionFilter = UI.combo(), locationFilter = UI.combo();
    private final JCheckBox lowOnly = new JCheckBox("Low stock / damaged only");
    private final JLabel totalItems, totalStock, lowStock, damaged;
    private final DefaultTableModel model = UI.model("Equipment ID", "Equipment Name", "Category",
            "Quantity", "Condition", "Location", "Stock");
    private final DefaultTableModel categoryModel = UI.model("Category", "Items", "Total Quantity",
            "Low Stock Items", "Damaged Items");
    private final JTable table = UI.table(model);
    private final JLabel countLabel = UI.subtitle(" ");
    private boolean loading;

    public EquipmentStockPage() {
        JPanel cards = UI.cardRow(4);
        totalItems = UI.statCard(cards, "Equipment Items", Theme.MAIN_BLUE);
        totalStock = UI.statCard(cards, "Total Equipment Quantity", Theme.MAIN_BLUE);
        lowStock = UI.statCard(cards, "Low Stock Items (" + Facilities.LOW_STOCK + " or less)", Theme.ABSENT);
        damaged = UI.statCard(cards, "Damaged Items", Theme.ABSENT);

        conditionFilter.addItem(ALL_CONDITIONS);
        for (String c : Facilities.CONDITIONS) conditionFilter.addItem(c);
        for (JComboBox<String> c : List.of(categoryFilter, conditionFilter, locationFilter)) {
            c.setPreferredSize(new Dimension(c == conditionFilter ? 140 : 170, 34));
            UI.onSelect(c, () -> { if (!loading) applyFilters(); });
        }
        UI.onChange(searchField, this::applyFilters);
        lowOnly.setOpaque(false);
        lowOnly.setFont(Theme.font(13));
        lowOnly.addActionListener(e -> applyFilters());

        JButton clear = UI.button("Clear", UI.Kind.SECONDARY);
        clear.addActionListener(e -> {
            loading = true;
            searchField.setText("");
            categoryFilter.setSelectedIndex(0);
            conditionFilter.setSelectedIndex(0);
            locationFilter.setSelectedIndex(0);
            lowOnly.setSelected(false);
            loading = false;
            applyFilters();
        });
        JButton export = UI.button("Export CSV", UI.Kind.SECONDARY);
        export.addActionListener(e -> Facilities.exportWithChooser(table, model, "Equipment_Stock_Report.csv"));
        JButton print = UI.button("Print Report");
        print.addActionListener(e -> {
            try {
                table.print(JTable.PrintMode.FIT_WIDTH,
                        new MessageFormat(academy.common.Brand.NAME + " - Equipment Stock Report"), new MessageFormat("Page {0}"));
            } catch (PrinterException ex) {
                UI.error(table, "Could not print: " + ex.getMessage());
            }
        });

        table.getColumnModel().getColumn(4).setCellRenderer(new UI.BadgeRenderer());
        table.getColumnModel().getColumn(6).setCellRenderer(new UI.BadgeRenderer());
        UI.setColumnWidths(table, 95, 190, 160, 75, 100, 140, 100);

        JPanel filters = UI.toolbar(UI.field("Search", searchField), UI.field("Category", categoryFilter),
                UI.field("Condition", conditionFilter), UI.field("Location", locationFilter), UI.field(" ", clear));
        JPanel options = new JPanel(new BorderLayout());
        options.setOpaque(false);
        options.add(lowOnly, BorderLayout.WEST);
        options.add(UI.toolbar(export, print), BorderLayout.EAST);

        JScrollPane stockScroll = UI.scroll(table);
        stockScroll.setPreferredSize(new Dimension(800, 300));
        JPanel stockBody = new JPanel(new BorderLayout(0, 8));
        stockBody.setOpaque(false);
        stockBody.add(countLabel, BorderLayout.NORTH);
        stockBody.add(stockScroll, BorderLayout.CENTER);

        JTable categoryTable = UI.table(categoryModel);
        JScrollPane categoryScroll = UI.scroll(categoryTable);
        categoryScroll.setPreferredSize(new Dimension(800, 200));

        JPanel filterBlock = new JPanel(new BorderLayout(0, 8));
        filterBlock.setOpaque(false);
        filterBlock.add(filters, BorderLayout.NORTH);
        filterBlock.add(options, BorderLayout.SOUTH);

        JPanel content = UI.stack(cards, filterBlock,
                UI.section("Stock Records", stockBody),
                UI.section("Summary by Category", categoryScroll));
        JScrollPane pageScroll = new JScrollPane(content);
        pageScroll.setBorder(null);
        pageScroll.getViewport().setBackground(Theme.WHITE);
        pageScroll.getVerticalScrollBar().setUnitIncrement(16);

        root = UI.page("Equipment Stock Reports",
                "View, search and filter equipment stock by category, condition and location; print or export the report.",
                pageScroll);
    }

    @Override public JComponent getComponent() { return root; }

    @Override
    public void refresh() {
        loading = true;
        refill(categoryFilter, ALL_CATEGORIES, Facilities.categories());
        refill(locationFilter, ALL_LOCATIONS, Facilities.locations());
        loading = false;
        applyFilters();
    }

    private static void refill(JComboBox<String> box, String all, List<String> values) {
        Object keep = box.getSelectedItem();
        box.removeAllItems();
        box.addItem(all);
        values.forEach(box::addItem);
        box.setSelectedItem(keep == null ? all : keep);
        if (box.getSelectedIndex() < 0) box.setSelectedIndex(0);
    }

    private void applyFilters() {
        String q = searchField.getText().trim().toLowerCase();
        String cat = categoryFilter.getSelectedIndex() <= 0 ? "" : String.valueOf(categoryFilter.getSelectedItem());
        String con = conditionFilter.getSelectedIndex() <= 0 ? "" : String.valueOf(conditionFilter.getSelectedItem());
        String loc = locationFilter.getSelectedIndex() <= 0 ? "" : String.valueOf(locationFilter.getSelectedItem());

        model.setRowCount(0);
        int items = 0, qty = 0, low = 0, dmg = 0;
        Map<String, int[]> byCategory = new LinkedHashMap<>();
        for (Equipment e : DataStore.equipment) {
            if (!cat.isEmpty() && !cat.equalsIgnoreCase(e.getCategory())) continue;
            if (!con.isEmpty() && !con.equalsIgnoreCase(e.getCondition())) continue;
            if (!loc.isEmpty() && !loc.equalsIgnoreCase(e.getLocation())) continue;
            if (lowOnly.isSelected() && !Facilities.needsAttention(e)) continue;
            String text = (e.getEquipmentId() + " " + e.getEquipmentName() + " " + e.getCategory() + " "
                    + e.getLocation()).toLowerCase();
            if (!q.isEmpty() && !text.contains(q)) continue;

            items++;
            qty += e.getQuantity();
            if (Facilities.isLowStock(e)) low++;
            if (Facilities.isDamaged(e)) dmg++;
            int[] c = byCategory.computeIfAbsent(e.getCategory(), k -> new int[4]);
            c[0]++;
            c[1] += e.getQuantity();
            if (Facilities.isLowStock(e)) c[2]++;
            if (Facilities.isDamaged(e)) c[3]++;
            model.addRow(new Object[] { e.getEquipmentId(), e.getEquipmentName(), e.getCategory(), e.getQuantity(),
                    e.getCondition(), e.getLocation(), Facilities.isLowStock(e) ? "Low Stock" : "OK" });
        }

        categoryModel.setRowCount(0);
        byCategory.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(en ->
                categoryModel.addRow(new Object[] { en.getKey(), en.getValue()[0], en.getValue()[1],
                        en.getValue()[2], en.getValue()[3] }));
        if (!byCategory.isEmpty()) categoryModel.addRow(new Object[] { "TOTAL", items, qty, low, dmg });

        // the cards follow the filters, so they always describe the report on screen
        totalItems.setText(String.valueOf(items));
        totalStock.setText(String.valueOf(qty));
        lowStock.setText(String.valueOf(low));
        damaged.setText(String.valueOf(dmg));
        countLabel.setText("Showing " + items + " of " + DataStore.equipment.size() + " items");
    }

    /** Used by tests: the table model of the stock report. */
    DefaultTableModel stockModel() { return model; }
}
