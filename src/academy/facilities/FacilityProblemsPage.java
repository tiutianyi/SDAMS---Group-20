package academy.facilities;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.List;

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

public class FacilityProblemsPage implements Page {

    private JPanel root;

    private JTextField searchField;

    private final DefaultTableModel model =
            UI.model("Problem ID", "Description", "Location",
                    "Reported By", "Date Reported", "Status");

    private JTable table;

    public FacilityProblemsPage() {

        // Search section
        searchField = new JTextField(20);

        javax.swing.JButton searchButton = UI.button("Search");
        javax.swing.JButton resetButton =
                UI.button("Reset", UI.Kind.SECONDARY);

        JPanel searchPanel = new JPanel();

        searchPanel.add(new JLabel("Search Problem:"));
        searchPanel.add(searchField);
        searchPanel.add(searchButton);
        searchPanel.add(resetButton);

        // Problems table
        table = UI.table(model);

        JScrollPane scroll = UI.scroll(table);

        // Update button
        javax.swing.JButton updateButton =
                UI.button("Update Problem Status");

        JPanel buttonPanel = new JPanel();
        buttonPanel.add(updateButton);

        // Main content
        JPanel content = new JPanel(new BorderLayout(10, 10));
        content.setBackground(Theme.WHITE);

        content.add(searchPanel, BorderLayout.NORTH);
        content.add(scroll, BorderLayout.CENTER);
        content.add(buttonPanel, BorderLayout.SOUTH);

        root = UI.page(
                "Facility Problem Management",
                "View, search and update facility problems reported by instructors.",
                content
        );

        // Button actions
        searchButton.addActionListener(e -> searchProblems());

        resetButton.addActionListener(e -> {
            searchField.setText("");
            refresh();
        });

        updateButton.addActionListener(e -> updateProblem());
    }

    @Override
    public JComponent getComponent() {
        return root;
    }

    @Override
    public void refresh() {

        model.setRowCount(0);

        List<FacilityProblem> problems =
                FacilityProblemManager.getProblemList();

        for (FacilityProblem p : problems) {
            addTableRow(p);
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

    // Search by problem ID, description or location.
    private void searchProblems() {

        String keyword = searchField.getText().trim();

        model.setRowCount(0);

        if (keyword.isEmpty()) {
            refresh();
            return;
        }

        List<FacilityProblem> results =
                FacilityProblemManager.searchProblems(keyword);

        for (FacilityProblem p : results) {
            addTableRow(p);
        }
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

        for (FacilityProblem p :
                FacilityProblemManager.getProblemList()) {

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

            FacilityProblemManager.updateProblemStatus(
                    problemId, newStatus
            );

            UI.info(root, "Facility problem updated successfully.");

            refresh();
        }
    }
}