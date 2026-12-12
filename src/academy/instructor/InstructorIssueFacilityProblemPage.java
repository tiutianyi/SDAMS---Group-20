package academy.instructor;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;

import academy.common.Page;
import academy.common.Theme;
import academy.common.UI;
import academy.data.DataStore;
import academy.model.FacilityProblem;
import academy.model.Instructor;

public class InstructorIssueFacilityProblemPage implements Page {

    private final Instructor instructor;

    private JPanel root;
    private JTextField searchField;
    private JTable table;
    private boolean showingArchive = false;

    private final DefaultTableModel model = UI.model(
            "Problem ID", "Description", "Report Type", "Date Reported", "Status"
    );

    public InstructorIssueFacilityProblemPage(Instructor instructor) {
        this.instructor = instructor;

        
        searchField = new JTextField(22);
        JButton searchButton = UI.button("Search");
        JButton resetButton = UI.button("Reset", UI.Kind.SECONDARY);

        JButton activeButton = UI.button("Active Reports");
        JButton archiveButton = UI.button("Archive", UI.Kind.SECONDARY);

        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        searchPanel.setBackground(Theme.WHITE);

        searchPanel.add(activeButton);
        searchPanel.add(archiveButton);
        searchPanel.add(new JLabel("Search:"));
        searchPanel.add(searchField);
        searchPanel.add(searchButton);
        searchPanel.add(resetButton);


        JButton addButton = UI.button("+ Report New Problem");

        JPanel topPanel = new JPanel(new BorderLayout(10, 10));
        topPanel.setBackground(Theme.WHITE);
        topPanel.add(searchPanel, BorderLayout.CENTER);
        topPanel.add(addButton, BorderLayout.EAST);

        table = UI.table(model);
        table.getColumnModel().getColumn(4)
                .setCellRenderer(new StatusRenderer());

        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 1) {
                    int row = table.rowAtPoint(e.getPoint());
                    if (row >= 0) {
                        table.setRowSelectionInterval(row, row);
                        viewReportDetails((String) model.getValueAt(row, 0));
                    }
                }
            }
        });

        JScrollPane tableScroll = UI.scroll(table);

        JPanel content = new JPanel(new BorderLayout(10, 15));
        content.setBackground(Theme.WHITE);
        content.add(topPanel, BorderLayout.NORTH);
        content.add(tableScroll, BorderLayout.CENTER);

        root = UI.page(
                "Issue Facility Problem",
                "Report facility issues and manage your submitted reports.",
                content
        );

        searchButton.addActionListener(e -> searchReports());
        searchField.addActionListener(e -> searchReports());

        activeButton.addActionListener(e -> {
            showingArchive = false;
            searchField.setText("");
            refresh();
        });

        archiveButton.addActionListener(e -> {
            showingArchive = true;
            searchField.setText("");
            refresh();
        });

        resetButton.addActionListener(e -> {
            searchField.setText("");
            refresh();
        });

        addButton.addActionListener(e -> addNewReport());
        refresh();
    }

    @Override
    public JComponent getComponent() {
        return root;
    }

    @Override
    public void refresh() {
        model.setRowCount(0);
        for (FacilityProblem p : getMyReports()) {
            addTableRow(p);
        }
    }

    private List<FacilityProblem> getMyReports() {
    List<FacilityProblem> results = new ArrayList<>();

    for (FacilityProblem p : DataStore.facilityProblems) {

        boolean isMyReport =
                p.getReportedBy().equalsIgnoreCase(instructor.getId());

        boolean isCorrectView =
                p.isDeleted() == showingArchive;

        if (isMyReport && isCorrectView) {
            results.add(p);
        }
    }

    return results;
}

    private void addTableRow(FacilityProblem p) {
        model.addRow(new Object[]{
                p.getProblemId(),
                p.getDescription(),
                p.getLocation(),
                displayDate(p.getDateReported()),
                p.getStatus()
        });
    }

    private void searchReports() {
        String keyword = searchField.getText().trim().toLowerCase();
        model.setRowCount(0);

        for (FacilityProblem p : getMyReports()) {
            boolean matched =
                    p.getProblemId().toLowerCase().contains(keyword)
                    || p.getDescription().toLowerCase().contains(keyword)
                    || p.getLocation().toLowerCase().contains(keyword);

            if (matched) {
                addTableRow(p);
            }
        }
    }

    private FacilityProblem findReport(String problemId) {
        for (FacilityProblem p : getMyReports()) {
            if (p.getProblemId().equals(problemId)) {
                return p;
            }
        }
        return null;
    }

    private void viewReportDetails(String problemId) {
        FacilityProblem p = findReport(problemId);
        if (p == null) {
            return;
        }

        Instructor reportedInstructor = DataStore.instructor(p.getReportedBy());
        String instructorName = reportedInstructor != null
                ? reportedInstructor.getName()
                : p.getReportedBy();

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        addDetailRow(panel, gbc, 0, "Problem ID", p.getProblemId());
        addDetailRow(panel, gbc, 1, "Reported By", instructorName);
        addDetailRow(panel, gbc, 2, "Report Type", p.getLocation());
        addDetailRow(panel, gbc, 3, "Date Reported", displayDate(p.getDateReported()));

        if (p.isDeleted()) {
            addDetailRow(
                    panel, gbc, 4,
                    "Archived Date",
                    p.getDeletedDate()
            );
        }

        gbc.gridx = 0;
        gbc.gridy = p.isDeleted() ? 5 : 4;
        gbc.weightx = 0;
        JLabel statusTitle = new JLabel("Status");
        statusTitle.setFont(Theme.bold(13));
        panel.add(statusTitle, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;
        JLabel statusLabel = new JLabel(p.getStatus());
        styleStatusLabel(statusLabel, p.getStatus());
        panel.add(statusLabel, gbc);

        gbc.gridx = 0;
        gbc.gridy = p.isDeleted() ? 6 : 5;
        gbc.weightx = 0;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        JLabel descriptionTitle = new JLabel("Description");
        descriptionTitle.setFont(Theme.bold(13));
        panel.add(descriptionTitle, gbc);

        JTextArea description = new JTextArea(p.getDescription(), 5, 28);
        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        description.setEditable(false);
        description.setFont(Theme.font(13));
        description.setBackground(new Color(245, 247, 250));
        description.setBorder(BorderFactory.createEmptyBorder(9, 9, 9, 9));

        JScrollPane descriptionScroll = new JScrollPane(description);
        descriptionScroll.setPreferredSize(new Dimension(340, 115));

        gbc.gridx = 1;
        gbc.weightx = 1;
        gbc.weighty = 1;
        gbc.fill = GridBagConstraints.BOTH;
        panel.add(descriptionScroll, gbc);

        
        Object[] options;
        // Once the Facilities Officer has started (In Progress / Resolved) the report can no longer be edited,
        // so the officer never works on something different from what was reported.
        boolean editable = "Pending".equalsIgnoreCase(p.getStatus());

        if (showingArchive) {
            options = new Object[]{"Close"};
        } else if (editable) {
            options = new Object[]{"Edit Report", "Delete", "Close"};
        } else {
            options = new Object[]{"Delete", "Close"};
            JLabel locked = new JLabel("<html>This report is " + p.getStatus()
                    + " by the Facilities Officer, so it can no longer be edited.</html>");
            locked.setFont(Theme.font(12));
            locked.setForeground(Theme.GRAY);
            GridBagConstraints lockGbc = new GridBagConstraints();
            lockGbc.gridx = 0;
            lockGbc.gridy = 20;
            lockGbc.gridwidth = 2;
            lockGbc.anchor = GridBagConstraints.WEST;
            lockGbc.insets = new Insets(10, 8, 0, 8);
            panel.add(locked, lockGbc);
        }

        int choice = JOptionPane.showOptionDialog(
                root, panel, "Facility Problem Details",
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE,
                null, options, options[options.length - 1]
        );

        if (!showingArchive && choice >= 0) {
            String picked = String.valueOf(options[choice]);
            if (picked.equals("Edit Report")) {
                editReport(p);
            } else if (picked.equals("Delete")) {
                archiveReport(p);
            }
        }
    }

    private void addDetailRow(
            JPanel panel, GridBagConstraints gbc, int row,
            String title, String value) {

        gbc.gridy = row;
        gbc.gridx = 0;
        gbc.weightx = 0;
        gbc.weighty = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(Theme.bold(13));
        panel.add(titleLabel, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;

        JLabel valueLabel = new JLabel(value);
        valueLabel.setFont(Theme.font(13));
        panel.add(valueLabel, gbc);
    }

    private void addNewReport() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));
        panel.setPreferredSize(new Dimension(440, 470));

        JLabel heading = new JLabel("Submit a Facility Issue");
        heading.setFont(Theme.bold(19));
        heading.setForeground(Theme.DARK_BLUE);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel(
                "Please provide the details of the facility problem."
        );
        subtitle.setFont(Theme.font(12));
        subtitle.setForeground(Color.GRAY);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        panel.add(heading);
        panel.add(Box.createVerticalStrut(5));
        panel.add(subtitle);
        panel.add(Box.createVerticalStrut(20));

        JTextField reportedByField = createReadOnlyField(instructor.getName());
        addFormField(panel, "Reported By", reportedByField);

        JTextField dateField = createReadOnlyField(LocalDate.now().toString());
        addFormField(panel, "Date Reported", dateField);

        String[] reportTypes = {
                "Select a report type",
                "Equipment",
                "Air Conditioning",
                "Lighting",
                "Facility / Room",
                "Cleanliness",
                "Other"
        };

        JComboBox<String> typeCombo = new JComboBox<>(reportTypes);
        typeCombo.setFont(Theme.font(13));
        typeCombo.setBackground(Color.WHITE);
        typeCombo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        addFormField(panel, "Report Type", typeCombo);

        JLabel otherLabel = new JLabel("Please specify");
        otherLabel.setFont(Theme.bold(12));

        JTextField otherField = new JTextField();
        otherField.setFont(Theme.font(13));
        otherField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));

        JPanel otherPanel = new JPanel();
        otherPanel.setLayout(new BoxLayout(otherPanel, BoxLayout.Y_AXIS));
        otherPanel.setBackground(Color.WHITE);
        otherPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        otherPanel.add(otherLabel);
        otherPanel.add(Box.createVerticalStrut(6));
        otherPanel.add(otherField);
        otherPanel.setVisible(false);

        panel.add(otherPanel);
        panel.add(Box.createVerticalStrut(15));

        typeCombo.addActionListener(e -> {
            boolean isOther = "Other".equals(typeCombo.getSelectedItem());
            otherPanel.setVisible(isOther);
            panel.revalidate();
            panel.repaint();
        });

        JLabel descriptionLabel = new JLabel("Problem Description");
        descriptionLabel.setFont(Theme.bold(12));
        descriptionLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextArea descriptionArea = new JTextArea(5, 30);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        descriptionArea.setFont(Theme.font(13));
        descriptionArea.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JScrollPane descriptionScroll = new JScrollPane(descriptionArea);
        descriptionScroll.setPreferredSize(new Dimension(400, 115));
        descriptionScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 115));
        descriptionScroll.setAlignmentX(Component.LEFT_ALIGNMENT);

        panel.add(descriptionLabel);
        panel.add(Box.createVerticalStrut(6));
        panel.add(descriptionScroll);

        int result = JOptionPane.showConfirmDialog(
                root, panel, "Report a New Facility Problem",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE
        );

        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        String selectedType = (String) typeCombo.getSelectedItem();

        if (selectedType == null
                || selectedType.equals("Select a report type")) {
            UI.error(root, "Please select a Report Type.");
            return;
        }

        String reportType;

        if (selectedType.equals("Other")) {
            String otherType = cleanInput(otherField.getText());

            if (otherType.isEmpty()) {
                UI.error(root, "Please specify the Other report type.");
                return;
            }

            reportType = "Other - " + otherType;
        } else {
            reportType = selectedType;
        }

        String description = cleanInput(descriptionArea.getText());

        if (description.isEmpty()) {
            UI.error(root, "Please enter the Problem Description.");
            return;
        }

        String problemId = generateProblemId();

        // Report Type is stored in the existing location field.
        // This avoids changing the shared FacilityProblem model.
        FacilityProblem newProblem = new FacilityProblem(
                problemId,
                description,
                reportType,
                instructor.getId(),
                LocalDate.now().toString(),
                "Pending"
        );

        DataStore.addFacilityProblem(newProblem);

        UI.info(
                root,
                "Your facility problem has been submitted successfully.\n"
                + "Problem ID: " + problemId
        );

        refresh();
    }

    private JTextField createReadOnlyField(String value) {
        JTextField field = new JTextField(value);

        // Read-only: users can view the information but cannot edit it.
        field.setEditable(false);
        field.setFocusable(false);
        field.setCursor(Cursor.getDefaultCursor());

        // Keep the text clear while using a muted read-only appearance.
        field.setBackground(new Color(242, 244, 248));
        field.setForeground(new Color(105, 112, 125));
        field.setCaretColor(new Color(242, 244, 248));
        field.setSelectionColor(new Color(242, 244, 248));
        field.setSelectedTextColor(new Color(105, 112, 125));
        field.setFont(Theme.font(13));

        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(225, 229, 236)),
                BorderFactory.createEmptyBorder(7, 9, 7, 9)
        ));

        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        return field;
    }

    private void addFormField(
            JPanel panel, String title, JComponent input) {

        JLabel label = new JLabel(title);
        label.setFont(Theme.bold(12));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        input.setAlignmentX(Component.LEFT_ALIGNMENT);

        panel.add(label);
        panel.add(Box.createVerticalStrut(6));
        panel.add(input);
        panel.add(Box.createVerticalStrut(15));
    }
    
    private void archiveReport(FacilityProblem p) {

        int confirm = JOptionPane.showConfirmDialog(
                root,
                "Are you sure you want to archive this facility report?\n"
                        + "Problem ID: " + p.getProblemId(),
                "Confirm Archive",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );

        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        DataStore.archiveFacilityProblem(p.getProblemId());

        UI.info(root, "Facility report archived successfully.");

        refresh();
    }

    private void editReport(FacilityProblem p) {
        if (!"Pending".equalsIgnoreCase(p.getStatus())) {
            UI.error(root, "This report is already " + p.getStatus() + " and can no longer be edited.");
            return;
        }
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));
        panel.setPreferredSize(new Dimension(440, 540));

        JLabel heading = new JLabel("Edit Facility Report");
        heading.setFont(Theme.bold(19));
        heading.setForeground(Theme.DARK_BLUE);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel(
                "Update the report type or provide more details about the issue."
        );
        subtitle.setFont(Theme.font(12));
        subtitle.setForeground(Color.GRAY);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        panel.add(heading);
        panel.add(Box.createVerticalStrut(5));
        panel.add(subtitle);
        panel.add(Box.createVerticalStrut(18));

        // Read-only report information
        addFormField(panel, "Problem ID", createReadOnlyField(p.getProblemId()));

        Instructor reportedInstructor = DataStore.instructor(p.getReportedBy());
        String instructorName = reportedInstructor != null
                ? reportedInstructor.getName()
                : p.getReportedBy();
        addFormField(panel, "Reported By", createReadOnlyField(instructorName));
        addFormField(panel, "Date Reported", createReadOnlyField(p.getDateReported()));
        addFormField(panel, "Current Status", createReadOnlyField(p.getStatus()));

        // Editable report type
        JTextField typeField = new JTextField(p.getLocation());
        typeField.setFont(Theme.font(13));
        typeField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(220, 225, 235)),
                BorderFactory.createEmptyBorder(7, 9, 7, 9)
        ));
        typeField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        addFormField(panel, "Report Type", typeField);

        // Editable problem description
        JLabel descriptionLabel = new JLabel("Problem Description");
        descriptionLabel.setFont(Theme.bold(12));
        descriptionLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextArea descriptionArea = new JTextArea(p.getDescription(), 6, 30);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        descriptionArea.setFont(Theme.font(13));
        descriptionArea.setBorder(BorderFactory.createEmptyBorder(9, 9, 9, 9));
        descriptionArea.setBackground(new Color(250, 251, 253));

        JScrollPane descriptionScroll = new JScrollPane(descriptionArea);
        descriptionScroll.setPreferredSize(new Dimension(400, 125));
        descriptionScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 125));
        descriptionScroll.setAlignmentX(Component.LEFT_ALIGNMENT);

        panel.add(descriptionLabel);
        panel.add(Box.createVerticalStrut(6));
        panel.add(descriptionScroll);

        Object[] options = {"Save Changes", "Cancel"};
        int result = JOptionPane.showOptionDialog(
                root,
                panel,
                "Edit Facility Problem",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.PLAIN_MESSAGE,
                null,
                options,
                options[1]
        );

        if (result != 0) {
            return;
        }

        String reportType = cleanInput(typeField.getText());
        String description = cleanInput(descriptionArea.getText());

        if (reportType.isEmpty() || description.isEmpty()) {
            UI.error(root, "Report Type and Problem Description cannot be empty.");
            return;
        }

        // Only update the editable fields. ID, instructor, date and status stay unchanged.
        p.setLocation(reportType);
        p.setDescription(description);

        DataStore.updateFacilityProblem(p);
        UI.info(root, "Facility problem updated successfully.");
        refresh();
    }

    private String generateProblemId() {
        List<String> existingIds = new ArrayList<>();

        for (FacilityProblem p : DataStore.facilityProblems) {
            existingIds.add(p.getProblemId());
        }

        return DataStore.nextId(existingIds, "FP", 3);
    }

    private void styleStatusLabel(JLabel label, String status) {
        label.setOpaque(true);
        label.setHorizontalAlignment(SwingConstants.CENTER);
        label.setFont(Theme.bold(12));
        label.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));

        switch (status.toLowerCase()) {
            case "pending":
                label.setForeground(new Color(100, 100, 100));
                label.setBackground(new Color(235, 235, 235));
                break;
            case "resolved":
                label.setForeground(new Color(22, 120, 70));
                label.setBackground(new Color(220, 245, 230));
                break;
            case "rejected":
                label.setForeground(new Color(190, 45, 45));
                label.setBackground(new Color(255, 225, 225));
                break;
            default:
                label.setForeground(new Color(50, 90, 150));
                label.setBackground(new Color(225, 235, 250));
                break;
        }
    }

    private class StatusRenderer extends JLabel
            implements TableCellRenderer {

        public StatusRenderer() {
            setOpaque(true);
            setHorizontalAlignment(SwingConstants.CENTER);
            setFont(Theme.bold(12));
            setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {

            String status = value == null ? "" : value.toString();
            setText(status);
            styleStatusLabel(this, status);
            return this;
        }
    }

    private String cleanInput(String value) {
        return value == null
                ? ""
                : value.replace("|", "/")
                       .replace("\n", " ")
                       .replace("\r", " ")
                       .trim();
    }

    /** Shows a stored date (2026-12-01) the same way as the rest of the system (01 Dec 2026). */
    private static String displayDate(String stored) {
        try {
            return academy.data.Format.date(LocalDate.parse(stored));
        } catch (Exception e) {
            return stored;
        }
    }
}
