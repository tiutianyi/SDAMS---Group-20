package academy.facilities;

import java.awt.BorderLayout;
import java.awt.Dimension;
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
import academy.common.UI;
import academy.data.DataStore;
import academy.model.FacilityProblem;

/** Facility Problems: view, search, filter and update problems reported by instructors. */
public class FacilityProblemsPage implements Page {

    private static final String ALL_STATUSES = "All Statuses", ALL_TYPES = "All Types";

    private final JPanel root;
    private final JTextField searchField = UI.textField(20);
    private final JComboBox<String> statusFilter = UI.combo();
    private final JComboBox<String> typeFilter = UI.combo();
    private final DefaultTableModel model = UI.model("Problem ID", "Date Reported", "Report Type",
            "Description", "Reported By", "Status");
    private final JTable table = UI.table(model);
    private final List<FacilityProblem> shown = new ArrayList<>();
    private final JLabel countLabel = UI.subtitle(" ");
    private boolean loading;

    public FacilityProblemsPage() {
        statusFilter.addItem(ALL_STATUSES);
        for (String s : Facilities.PROBLEM_STATUSES) statusFilter.addItem(s);
        statusFilter.setPreferredSize(new Dimension(150, 34));
        typeFilter.setPreferredSize(new Dimension(170, 34));
        UI.onChange(searchField, this::applyFilters);
        UI.onSelect(statusFilter, () -> { if (!loading) applyFilters(); });
        UI.onSelect(typeFilter, () -> { if (!loading) applyFilters(); });

        table.getColumnModel().getColumn(5).setCellRenderer(new UI.BadgeRenderer());
        UI.setColumnWidths(table, 85, 105, 130, 330, 180, 110);
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { if (e.getClickCount() == 2) viewProblem(); }
        });

        JButton view = UI.button("View", UI.Kind.SECONDARY);
        JButton update = UI.button("Update Status");
        JButton clear = UI.button("Clear", UI.Kind.SECONDARY);
        view.addActionListener(e -> viewProblem());
        update.addActionListener(e -> updateProblem());
        clear.addActionListener(e -> {
            loading = true;
            searchField.setText("");
            statusFilter.setSelectedIndex(0);
            typeFilter.setSelectedIndex(0);
            loading = false;
            applyFilters();
        });

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(UI.toolbar(UI.field("Search", searchField), UI.field("Status", statusFilter),
                UI.field("Report Type", typeFilter), UI.field(" ", clear)), BorderLayout.WEST);
        top.add(UI.toolbar(UI.field(" ", view), UI.field(" ", update)), BorderLayout.EAST);

        JPanel north = new JPanel(new BorderLayout(0, 8));
        north.setOpaque(false);
        north.add(top, BorderLayout.NORTH);
        north.add(countLabel, BorderLayout.SOUTH);

        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setOpaque(false);
        content.add(north, BorderLayout.NORTH);
        content.add(UI.scroll(table), BorderLayout.CENTER);

        root = UI.page("Facility Problem Management",
                "View, search, filter and update facility problems reported by instructors (newest first).", content);
    }

    @Override public JComponent getComponent() { return root; }

    @Override
    public void refresh() {
        loading = true;
        Object keep = typeFilter.getSelectedItem();
        typeFilter.removeAllItems();
        typeFilter.addItem(ALL_TYPES);
        List<String> types = new ArrayList<>(List.of(Facilities.REPORT_TYPES));
        DataStore.facilityProblems.stream().map(Facilities::reportType).filter(t -> !t.equals("-"))
                .filter(t -> types.stream().noneMatch(x -> x.equalsIgnoreCase(t))).distinct().sorted().forEach(types::add);
        types.forEach(typeFilter::addItem);
        typeFilter.setSelectedItem(keep == null ? ALL_TYPES : keep);
        if (typeFilter.getSelectedIndex() < 0) typeFilter.setSelectedIndex(0);
        loading = false;
        applyFilters();
    }

    private void applyFilters() {
        String query = searchField.getText().trim().toLowerCase();
        String status = statusFilter.getSelectedIndex() <= 0 ? "" : String.valueOf(statusFilter.getSelectedItem());
        String type = typeFilter.getSelectedIndex() <= 0 ? "" : String.valueOf(typeFilter.getSelectedItem());
        model.setRowCount(0);
        shown.clear();
        List<FacilityProblem> active = Facilities.activeProblems();
        for (FacilityProblem p : active) {
            if (!status.isEmpty() && !status.equalsIgnoreCase(p.getStatus())) continue;
            if (!type.isEmpty() && !type.equalsIgnoreCase(Facilities.reportType(p))) continue;
            String text = (p.getProblemId() + " " + p.getDescription() + " " + Facilities.reportType(p) + " "
                    + Facilities.reporter(p) + " " + p.getStatus() + " " + Facilities.reportedText(p)).toLowerCase();
            if (!query.isEmpty() && !text.contains(query)) continue;
            shown.add(p);
            model.addRow(new Object[] { p.getProblemId(), Facilities.reportedText(p), Facilities.reportType(p),
                    p.getDescription(), Facilities.reporter(p), p.getStatus() });
        }
        long open = active.stream().filter(Facilities::isOpen).count();
        countLabel.setText("Showing " + shown.size() + " of " + active.size() + " problems   |   " + open + " still open");
    }

    private FacilityProblem selected() {
        int row = table.getSelectedRow();
        if (row < 0) { UI.error(root, "Please select a facility problem first."); return null; }
        return shown.get(table.convertRowIndexToModel(row));
    }

    /* ---------------- Update status ---------------- */

    private void updateProblem() {
        FacilityProblem p = selected();
        if (p == null) return;

        JComboBox<String> statusBox = UI.combo();
        for (String s : Facilities.PROBLEM_STATUSES) statusBox.addItem(s);
        statusBox.setSelectedItem(p.getStatus());

        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setOpaque(false);
        body.add(UI.details("Problem ID", p.getProblemId(), "Report Type", Facilities.reportType(p),
                "Description", p.getDescription(), "Reported By", Facilities.reporter(p),
                "Date Reported", Facilities.reportedText(p), "Current Status", p.getStatus()), BorderLayout.CENTER);
        JPanel pick = new JPanel(new GridBagLayout());
        pick.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.anchor = GridBagConstraints.WEST;
        g.insets = new Insets(0, 0, 0, 0);
        pick.add(UI.field("New Status", statusBox), g);
        body.add(pick, BorderLayout.SOUTH);

        JButton cancel = UI.button("Cancel", UI.Kind.SECONDARY);
        JButton save = UI.button("Save Status");
        JDialog d = UI.dialog(root, "Update Facility Problem", body, cancel, save);
        cancel.addActionListener(e -> d.dispose());
        save.addActionListener(e -> {
            String newStatus = String.valueOf(statusBox.getSelectedItem());
            if (newStatus.equalsIgnoreCase(p.getStatus())) { d.dispose(); return; }
            if ("Resolved".equalsIgnoreCase(p.getStatus())
                    && !UI.confirm(d, "This problem is already Resolved. Re-open it as " + newStatus + "?")) return;
            DataStore.updateFacilityProblemStatus(p.getProblemId(), newStatus);
            d.dispose();
            refresh();
            UI.info(root, p.getProblemId() + " is now " + newStatus + ".\nThe instructor will see the new status on their page.");
        });
        d.setVisible(true);
    }

    /* ---------------- View ---------------- */

    private void viewProblem() {
        FacilityProblem p = selected();
        if (p == null) return;
        long days = Facilities.daysOpen(p);
        JPanel body = UI.details(
                "Problem ID", p.getProblemId(),
                "Report Type", Facilities.reportType(p),
                "Description", p.getDescription(),
                "Reported By", Facilities.reporter(p),
                "Date Reported", Facilities.reportedText(p) + (Facilities.isOpen(p) && days > 0 ? "  (" + days + " day(s) ago)" : ""),
                "Status", p.getStatus());
        JButton close = UI.button("Close", UI.Kind.SECONDARY);
        JDialog d = UI.dialog(root, "Facility Problem Details", body, close);
        close.addActionListener(x -> d.dispose());
        d.setVisible(true);
    }
}
