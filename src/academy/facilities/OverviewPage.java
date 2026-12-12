package academy.facilities;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

import academy.common.Page;
import academy.common.Theme;
import academy.common.UI;
import academy.data.DataStore;
import academy.model.Equipment;
import academy.model.FacilityProblem;

/** Overview: summary cards, a "Needs Attention" list and the equipment inventory at a glance. */
public class OverviewPage implements Page {

    private final FacilitiesOfficerFrame frame;
    private final JPanel root;
    private final JLabel totalEquipment, totalQuantity, lowStock, damaged, pendingProblems, inProgress;
    private final DefaultTableModel attentionModel = UI.model("Type", "ID", "Item / Problem", "Detail", "Status");
    private final DefaultTableModel equipmentModel =
            UI.model("Equipment ID", "Equipment Name", "Category", "Quantity", "Condition", "Stock");
    private final JTable attentionTable;
    private final List<String> attentionPages = new ArrayList<>();
    private final JLabel attentionNote = UI.subtitle(" ");

    public OverviewPage(FacilitiesOfficerFrame frame) {
        this.frame = frame;

        JPanel cards = UI.cardRow(3);
        totalEquipment = UI.statCard(cards, "Equipment Items", Theme.MAIN_BLUE);
        totalQuantity = UI.statCard(cards, "Total Quantity", Theme.MAIN_BLUE);
        lowStock = UI.statCard(cards, "Low Stock Items (" + Facilities.LOW_STOCK + " or less)", Theme.ABSENT);
        damaged = UI.statCard(cards, "Damaged Equipment", Theme.ABSENT);
        pendingProblems = UI.statCard(cards, "Pending Problems", Theme.LATE);
        inProgress = UI.statCard(cards, "Problems In Progress", Theme.MAIN_BLUE);

        attentionTable = UI.table(attentionModel);
        attentionTable.getColumnModel().getColumn(4).setCellRenderer(new UI.BadgeRenderer());
        UI.setColumnWidths(attentionTable, 110, 70, 220, 320, 120);
        JScrollPane attentionScroll = UI.scroll(attentionTable);
        attentionScroll.setPreferredSize(new Dimension(800, 220));
        JButton open = UI.button("Open Selected");
        open.addActionListener(e -> {
            int row = attentionTable.getSelectedRow();
            if (row < 0) { UI.error(attentionTable, "Please select a row first."); return; }
            frame.showPage(attentionPages.get(row));
        });
        JPanel south = new JPanel(new BorderLayout());
        south.setOpaque(false);
        south.add(attentionNote, BorderLayout.WEST);
        south.add(UI.toolbar(open), BorderLayout.EAST);
        JPanel attentionBody = new JPanel(new BorderLayout(0, 10));
        attentionBody.setOpaque(false);
        attentionBody.add(attentionScroll, BorderLayout.CENTER);
        attentionBody.add(south, BorderLayout.SOUTH);

        JTable equipmentTable = UI.table(equipmentModel);
        equipmentTable.getColumnModel().getColumn(4).setCellRenderer(new UI.BadgeRenderer());
        equipmentTable.getColumnModel().getColumn(5).setCellRenderer(new UI.BadgeRenderer());
        JScrollPane tableScroll = UI.scroll(equipmentTable);
        tableScroll.setPreferredSize(new Dimension(800, 250));

        JPanel content = UI.stack(cards,
                UI.section("Needs Attention", attentionBody),
                UI.section("Equipment Inventory Overview", tableScroll));
        JScrollPane pageScroll = new JScrollPane(content);
        pageScroll.setBorder(null);
        pageScroll.getViewport().setBackground(Theme.WHITE);
        pageScroll.getVerticalScrollBar().setUnitIncrement(16);

        root = UI.page("Overview", "Welcome back, Facilities Officer. Here is what needs your attention today.", pageScroll);
    }

    @Override public JComponent getComponent() { return root; }

    @Override
    public void refresh() {
        int quantity = 0, low = 0, dmg = 0;
        equipmentModel.setRowCount(0);
        for (Equipment e : DataStore.equipment) {
            quantity += e.getQuantity();
            if (Facilities.isLowStock(e)) low++;
            if (Facilities.isDamaged(e)) dmg++;
            equipmentModel.addRow(new Object[] { e.getEquipmentId(), e.getEquipmentName(), e.getCategory(),
                    e.getQuantity(), e.getCondition(), Facilities.isLowStock(e) ? "Low Stock" : "OK" });
        }
        totalEquipment.setText(String.valueOf(DataStore.equipment.size()));
        totalQuantity.setText(String.valueOf(quantity));
        lowStock.setText(String.valueOf(low));
        damaged.setText(String.valueOf(dmg));

        // archived (deleted) reports are not counted
        List<FacilityProblem> active = Facilities.activeProblems();
        pendingProblems.setText(String.valueOf(active.stream().filter(p -> "Pending".equalsIgnoreCase(p.getStatus())).count()));
        inProgress.setText(String.valueOf(active.stream().filter(p -> "In Progress".equalsIgnoreCase(p.getStatus())).count()));

        attentionModel.setRowCount(0);
        attentionPages.clear();
        for (FacilityProblem p : active) {
            if (!Facilities.isOpen(p)) continue;
            long days = Facilities.daysOpen(p);
            attentionModel.addRow(new Object[] { "Facility Problem", p.getProblemId(), Facilities.reportType(p),
                    p.getDescription() + "  (reported " + (days == 0 ? "today" : days + " day(s) ago") + ")", p.getStatus() });
            attentionPages.add(FacilitiesOfficerFrame.PROBLEMS);
        }
        for (Equipment e : DataStore.equipment) {
            if (!Facilities.needsAttention(e)) continue;
            String detail = (Facilities.isLowStock(e) ? "Only " + e.getQuantity() + " left" : "")
                    + (Facilities.isLowStock(e) && Facilities.isDamaged(e) ? ", " : "")
                    + (Facilities.isDamaged(e) ? "Condition: Damaged" : "") + "  -  " + e.getLocation();
            attentionModel.addRow(new Object[] { "Equipment", e.getEquipmentId(), e.getEquipmentName(), detail,
                    Facilities.isDamaged(e) ? "Damaged" : "Low Stock" });
            attentionPages.add(FacilitiesOfficerFrame.EQUIPMENT);
        }
        attentionNote.setText(attentionModel.getRowCount() == 0 ? "Nothing needs attention. Everything is in order."
                : attentionModel.getRowCount() + " item(s) need attention. Select one and click Open Selected.");
    }
}
