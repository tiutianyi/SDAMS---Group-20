package academy.instructor;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import academy.common.Page;
import academy.common.Theme;
import academy.common.UI;
import academy.data.DataStore;
import academy.data.Format;
import academy.model.ClassInfo;
import academy.model.Instructor;
import academy.model.Rating;

public class InstructorRatingsPage implements Page {

    private final Instructor instructor;

    private JPanel root;
    private final JPanel statsPanel = UI.cardRow(3);
    private final JLabel averageValue;
    private final JLabel totalValue;
    private final JLabel fiveStarValue;

    private final JLabel[] breakdownValues = new JLabel[5];

    private JTextField searchField;
    private JTextField fromDateField;
    private JTextField toDateField;
    private JComboBox<String> classFilter;

    private final DefaultTableModel model = UI.model(
            "Rating ID", "Date", "Student", "Class", "Rating", "Comment"
    );

    private final JTable table = UI.table(model);
    private final List<Rating> shownRatings = new ArrayList<>();

    public InstructorRatingsPage(Instructor instructor) {
        this.instructor = instructor;

        averageValue = UI.statCard(statsPanel, "Average Rating", Theme.LATE);
        totalValue = UI.statCard(statsPanel, "Total Reviews", Theme.MAIN_BLUE);
        fiveStarValue = UI.statCard(statsPanel, "5-Star Reviews", Theme.PRESENT);

        JPanel breakdownPanel = createBreakdownPanel();

        searchField = new JTextField(15);
        fromDateField = new JTextField(10);
        toDateField = new JTextField(10);

        classFilter = new JComboBox<>();
        classFilter.addItem("All Classes");
        for (ClassInfo c : DataStore.classes) {
            if (c.getInstructorId().equals(instructor.getId())) {
                classFilter.addItem(c.getId() + " - " + c.getName());
            }
        }

        JButton applyButton = UI.button("Apply Filters");
        JButton resetButton = UI.button("Reset", UI.Kind.SECONDARY);

        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 5));
        filterPanel.setBackground(Theme.WHITE);
        filterPanel.add(new JLabel("Search:"));
        filterPanel.add(searchField);
        filterPanel.add(new JLabel("Class:"));
        filterPanel.add(classFilter);
        filterPanel.add(new JLabel("From (YYYY-MM-DD):"));
        fromDateField.setToolTipText("Example: 2026-12-01");
        filterPanel.add(fromDateField);
        filterPanel.add(new JLabel("To (YYYY-MM-DD):"));
        toDateField.setToolTipText("Example: 2026-12-31");
        filterPanel.add(toDateField);
        filterPanel.add(applyButton);
        filterPanel.add(resetButton);

        table.getColumnModel().getColumn(4)
                .setCellRenderer(new StarRenderer());
        UI.setColumnWidths(table, 85, 105, 150, 190, 115, 330);

        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int row = table.rowAtPoint(e.getPoint());
                    if (row >= 0) {
                        viewRatingDetails(shownRatings.get(row));
                    }
                }
            }
        });

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setOpaque(false);
        top.add(statsPanel);
        top.add(Box.createVerticalStrut(12));
        top.add(breakdownPanel);
        top.add(Box.createVerticalStrut(14));
        top.add(filterPanel);

        JPanel body = new JPanel(new BorderLayout(0, 12));
        body.setOpaque(false);
        body.add(top, BorderLayout.NORTH);
        body.add(UI.scroll(table), BorderLayout.CENTER);

        root = UI.page(
                "Instructor Ratings",
                "View student feedback and rating performance for your classes.",
                body
        );

        applyButton.addActionListener(e -> applyFilters());
        searchField.addActionListener(e -> applyFilters());

        resetButton.addActionListener(e -> {
            searchField.setText("");
            fromDateField.setText("");
            toDateField.setText("");
            classFilter.setSelectedIndex(0);
            refresh();
        });

        refresh();
    }

    @Override
    public JComponent getComponent() {
        return root;
    }

    @Override
    public void refresh() {
        updateSummary(getInstructorRatings());
        populateTable(getInstructorRatings());
    }

    private List<Rating> getInstructorRatings() {
        List<Rating> result = new ArrayList<>();

        for (Rating rating : DataStore.ratings) {
            if (rating.getInstructorId().equals(instructor.getId())) {
                result.add(rating);
            }
        }

        result.sort(Comparator.comparing(Rating::getDate)
                .thenComparing(Rating::getId).reversed());

        return result;
    }

    private JPanel createBreakdownPanel() {
        JPanel panel = new JPanel(new GridLayout(1, 5, 10, 0));
        panel.setBackground(Theme.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.LIGHT_BLUE, 1, true),
                new EmptyBorder(12, 14, 12, 14)
        ));

        for (int stars = 5; stars >= 1; stars--) {
            JPanel item = new JPanel(new GridLayout(2, 1, 0, 4));
            item.setOpaque(false);

            JLabel title = new JLabel(
                    stars + " " + (stars == 1 ? "Star" : "Stars"),
                    SwingConstants.CENTER
            );
            title.setFont(Theme.bold(12));
            title.setForeground(Theme.DARKER_BLUE);

            JLabel count = new JLabel("0 reviews", SwingConstants.CENTER);
            count.setFont(Theme.font(12));
            count.setForeground(Theme.GRAY);

            breakdownValues[stars - 1] = count;

            item.add(title);
            item.add(count);
            panel.add(item);
        }

        return panel;
    }

    private void updateSummary(List<Rating> ratings) {
        int total = ratings.size();
        double average = ratings.stream()
                .mapToInt(Rating::getStars)
                .average()
                .orElse(0);

        int fiveStars = (int) ratings.stream()
                .filter(r -> r.getStars() == 5)
                .count();

        averageValue.setText(total == 0 ? "-" : String.format("%.1f / 5", average));
        totalValue.setText(String.valueOf(total));
        fiveStarValue.setText(String.valueOf(fiveStars));

        for (int stars = 1; stars <= 5; stars++) {
            final int target = stars;
            long count = ratings.stream()
                    .filter(r -> r.getStars() == target)
                    .count();

            breakdownValues[stars - 1].setText(
                    count + (count == 1 ? " review" : " reviews")
            );
        }
    }

    private void applyFilters() {
        String keyword = searchField.getText().trim().toLowerCase();
        String selectedClass = (String) classFilter.getSelectedItem();

        LocalDate fromDate = null;
        LocalDate toDate = null;

        try {
            if (!fromDateField.getText().trim().isEmpty()) {
                fromDate = LocalDate.parse(fromDateField.getText().trim());
            }

            if (!toDateField.getText().trim().isEmpty()) {
                toDate = LocalDate.parse(toDateField.getText().trim());
            }
        } catch (DateTimeParseException ex) {
            UI.error(root, "Please enter dates in YYYY-MM-DD format.");
            return;
        }

        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            UI.error(root, "The From date cannot be later than the To date.");
            return;
        }

        List<Rating> filtered = new ArrayList<>();

        for (Rating rating : getInstructorRatings()) {
            String studentName = DataStore.student(rating.getStudentId()).getName();
            String className = DataStore.className(rating.getClassId());

            boolean matchesKeyword =
                    keyword.isEmpty()
                    || rating.getId().toLowerCase().contains(keyword)
                    || studentName.toLowerCase().contains(keyword)
                    || className.toLowerCase().contains(keyword)
                    || rating.getComment().toLowerCase().contains(keyword);

            boolean matchesClass = selectedClass == null
                    || selectedClass.equals("All Classes")
                    || selectedClass.startsWith(rating.getClassId() + " - ");

            boolean matchesFrom = fromDate == null
                    || !rating.getDate().isBefore(fromDate);

            boolean matchesTo = toDate == null
                    || !rating.getDate().isAfter(toDate);

            if (matchesKeyword && matchesClass && matchesFrom && matchesTo) {
                filtered.add(rating);
            }
        }

        updateSummary(filtered);
        populateTable(filtered);
    }

    private void populateTable(List<Rating> ratings) {
        model.setRowCount(0);
        shownRatings.clear();

        for (Rating rating : ratings) {
            shownRatings.add(rating);

            model.addRow(new Object[]{
                    rating.getId(),
                    Format.date(rating.getDate()),
                    DataStore.student(rating.getStudentId()).getName(),
                    DataStore.className(rating.getClassId()),
                    rating.getStars(),
                    Format.orDash(rating.getComment())
            });
        }
    }

    private void viewRatingDetails(Rating rating) {
        JPanel details = UI.details(
                "Rating ID", rating.getId(),
                "Student", DataStore.student(rating.getStudentId()).getName(),
                "Class", DataStore.className(rating.getClassId()),
                "Rating", rating.getStars() + " / 5 stars",
                "Date", Format.date(rating.getDate()),
                "Comment", Format.orDash(rating.getComment())
        );

        JButton close = UI.button("Close", UI.Kind.SECONDARY);
        JDialog dialog = UI.dialog(root, "Student Rating Details", details, close);
        close.addActionListener(e -> dialog.dispose());
        dialog.setVisible(true);
    }

    private static class StarRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean selected,
                boolean focus, int row, int column) {

            super.getTableCellRendererComponent(
                    table, value, selected, false, row, column
            );

            int stars = value instanceof Integer ? (Integer) value : 0;
            setText(Format.stars(stars));
            setHorizontalAlignment(SwingConstants.CENTER);
            setForeground(Theme.LATE);
            setFont(Theme.symbol(16));

            if (!selected) {
                setBackground(Theme.WHITE);
            }

            return this;
        }
    }
}
