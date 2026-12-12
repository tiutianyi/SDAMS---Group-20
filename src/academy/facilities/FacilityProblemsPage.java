package academy.facilities;

import academy.data.DataStore;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.List;

import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

import academy.common.Page;
import academy.common.UI;
import academy.model.FacilityProblem;

public class FacilityProblemsPage implements Page {

    private JPanel root;

    private JTextField searchField = UI.textField(20);

    private final DefaultTableModel model =
            UI.model("Problem ID", "Description", "Location",
                    "Reported By", "Date Reported", "Status");

    private JTable table;

    public FacilityProblemsPage() {

         // Live search
        UI.onChange(searchField, this::refresh);

        // Problems table
        table = UI.table(model);

        // Action buttons
        javax.swing.JButton view = UI.button("View", UI.Kind.SECONDARY);
        javax.swing.JButton update = UI.button("Update", UI.Kind.SECONDARY);

        // Button actions
        view.addActionListener(e -> viewProblem());
        update.addActionListener(e -> updateProblem());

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
                UI.field(" ", update)
            ),
            BorderLayout.EAST
        );

        // Main content
        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setOpaque(false);

        content.add(top, BorderLayout.NORTH);
        content.add(UI.scroll(table), BorderLayout.CENTER);

        root = UI.page(
            "Facility Problem Management",
            "View, search and update facility problems reported by instructors.",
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

        List<FacilityProblem> problems = DataStore.facilityProblems;

        for (FacilityProblem p : problems) {

            String text = (
                p.getProblemId() + " " +
                p.getDescription() + " " +
                p.getLocation() + " " +
                p.getReportedBy()
            ).toLowerCase();

            if (!p.isDeleted() && text.contains(query)) {
                addTableRow(p);
            }
        }
    }

    // Display a problem in the table.
    private void addTableRow(FacilityProblem p) {

        model.addRow(new Object[] {
                p.getProblemId(),
                p.getDescription(),
                p.getLocation(),
                p.getReportedBy(),
                p.getDateReported(),
                p.getStatus()
        });
    }

    // Update the selected problem's status.
    private void updateProblem() {

        int selectedRow = table.getSelectedRow();

        if (selectedRow < 0) {
            UI.error(root, "Please select a facility problem first.");
            return;
        }

        String problemId = (String) model.getValueAt(selectedRow, 0);

        FacilityProblem selected = null;

        for (FacilityProblem p : DataStore.facilityProblems) {

            if (p.getProblemId().equals(problemId)) {
                selected = p;
                break;
            }
        }

        if (selected == null) {
            return;
        }

        String[] statuses = {
                "Pending",
                "In Progress",
                "Resolved"
        };

        JComboBox<String> statusBox =
                new JComboBox<>(statuses);

        statusBox.setSelectedItem(selected.getStatus());

        JPanel panel = new JPanel(new GridLayout(0, 2, 8, 8));

        panel.add(new JLabel("Problem ID:"));
        panel.add(new JLabel(selected.getProblemId()));

        panel.add(new JLabel("Description:"));
        panel.add(new JLabel(selected.getDescription()));

        panel.add(new JLabel("New Status:"));
        panel.add(statusBox);

        int result = JOptionPane.showConfirmDialog(
                root,
                panel,
                "Update Facility Problem",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );

        if (result == JOptionPane.OK_OPTION) {

            String newStatus = (String) statusBox.getSelectedItem();

            DataStore.updateFacilityProblemStatus(
                problemId, newStatus
            );

            UI.info(root, "Facility problem updated successfully.");

            refresh();
        }
    }
    private void viewProblem() {

        int selectedRow = table.getSelectedRow();

        if (selectedRow < 0) {
            UI.error(root, "Please select a facility problem to view.");
            return;
        }

        String problemId = model.getValueAt(selectedRow, 0).toString();

        for (FacilityProblem p : DataStore.facilityProblems) {

            if (p.getProblemId().equals(problemId)) {

                JPanel details = UI.details(
"Problem ID:", p.getProblemId(),
                    "Description:", p.getDescription(),
                    "Location:", p.getLocation(),
                    "Reported By:", p.getReportedBy(),
                    "Date Reported:", p.getDateReported(),
                    "Status:", p.getStatus()
                );

                JOptionPane.showMessageDialog(
                    root,
                    details,
                    "Facility Problem Details",
                    JOptionPane.INFORMATION_MESSAGE
                );

                return;
            }
        }

        UI.error(root, "Facility problem not found.");
    }
}