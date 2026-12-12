package academy.instructor;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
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

    private static final String[] PERIODS = {
            "All Time", "Last 7 Days", "Last 30 Days", "This Month", "Last 3 Months", "This Year"
    };
    private static final String[] STAR_OPTIONS = {
            "All Ratings", "5 Stars", "4 Stars", "3 Stars", "2 Stars", "1 Star"
    };

    private JTextField searchField;
    private JComboBox<String> periodFilter;
    private JComboBox<String> starFilter;
    private JComboBox<String> classFilter;
    private final JLabel countLabel = UI.subtitle(" ");
    private boolean loading;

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

        searchField = UI.textField(16);
        classFilter = UI.combo();
        fillClassFilter();
        periodFilter = UI.combo();
        for (String p : PERIODS) periodFilter.addItem(p);
        starFilter = UI.combo();
        for (String s : STAR_OPTIONS) starFilter.addItem(s);
        classFilter.setPreferredSize(new Dimension(220, 34));
        periodFilter.setPreferredSize(new Dimension(150, 34));
        starFilter.setPreferredSize(new Dimension(130, 34));

        JButton resetButton = UI.button("Reset", UI.Kind.SECONDARY);
        JButton viewButton = UI.button("View", UI.Kind.SECONDARY);

        JPanel filterPanel = new JPanel(new BorderLayout());
        filterPanel.setOpaque(false);
        filterPanel.add(UI.toolbar(UI.field("Search (student, class, comment)", searchField),
                UI.field("Class", classFilter), UI.field("Period", periodFilter),
                UI.field("Stars", starFilter), UI.field(" ", resetButton)), BorderLayout.WEST);
        filterPanel.add(UI.toolbar(UI.field(" ", viewButton)), BorderLayout.EAST);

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
        top.add(Box.createVerticalStrut(6));
        JPanel countRow = new JPanel(new BorderLayout());
        countRow.setOpaque(false);
        countRow.add(countLabel, BorderLayout.WEST);
        top.add(countRow);

        JPanel body = new JPanel(new BorderLayout(0, 12));
        body.setOpaque(false);
        body.add(top, BorderLayout.NORTH);
        body.add(UI.scroll(table), BorderLayout.CENTER);

        root = UI.page(
                "Instructor Ratings",
                "View student feedback and rating performance for your classes.",
                body
        );

        // filters apply straight away, like the other pages
        UI.onChange(searchField, this::applyFilters);
        for (JComboBox<String> box : List.of(classFilter, periodFilter, starFilter)) {
            UI.onSelect(box, () -> { if (!loading) applyFilters(); });
        }
        viewButton.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) { UI.error(root, "Please select a rating first."); return; }
            viewRatingDetails(shownRatings.get(row));
        });
        resetButton.addActionListener(e -> {
            loading = true;
            searchField.setText("");
            classFilter.setSelectedIndex(0);
            periodFilter.setSelectedIndex(0);
            starFilter.setSelectedIndex(0);
            loading = false;
            applyFilters();
        });

        refresh();
    }

    @Override
    public JComponent getComponent() {
        return root;
    }

    @Override
    public void refresh() {
        loading = true;
        fillClassFilter();   // new classes appear without restarting
        loading = false;
        applyFilters();
    }

    private void fillClassFilter() {
        Object keep = classFilter.getSelectedItem();
        classFilter.removeAllItems();
        classFilter.addItem("All Classes");
        for (ClassInfo c : DataStore.classes) {
            if (c.getInstructorId().equals(instructor.getId())) {
                classFilter.addItem(c.getId() + " - " + c.getName());
            }
        }
        if (keep != null) classFilter.setSelectedItem(keep);
        if (classFilter.getSelectedIndex() < 0) classFilter.setSelectedIndex(0);
    }

    /** Start date of the chosen period, or null for All Time. */
    private LocalDate periodStart() {
        LocalDate today = LocalDate.now();
        switch (String.valueOf(periodFilter.getSelectedItem())) {
            case "Last 7 Days": return today.minusDays(6);
            case "Last 30 Days": return today.minusDays(29);
            case "This Month": return today.withDayOfMonth(1);
            case "Last 3 Months": return today.minusMonths(3).plusDays(1);
            case "This Year": return today.withDayOfYear(1);
            default: return null;
        }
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
        if (searchField == null || root == null) return;
        String keyword = searchField.getText().trim().toLowerCase();
        String selectedClass = (String) classFilter.getSelectedItem();
        LocalDate fromDate = periodStart();
        int stars = starFilter.getSelectedIndex() <= 0 ? 0 : 6 - starFilter.getSelectedIndex();   // "5 Stars" is index 1

        List<Rating> all = getInstructorRatings();
        List<Rating> filtered = new ArrayList<>();
        for (Rating rating : all) {
            String studentName = DataStore.student(rating.getStudentId()).getName();
            String className = DataStore.className(rating.getClassId());
            boolean matchesKeyword = keyword.isEmpty()
                    || rating.getId().toLowerCase().contains(keyword)
                    || studentName.toLowerCase().contains(keyword)
                    || className.toLowerCase().contains(keyword)
                    || rating.getComment().toLowerCase().contains(keyword);
            boolean matchesClass = selectedClass == null || selectedClass.equals("All Classes")
                    || selectedClass.startsWith(rating.getClassId() + " - ");
            boolean matchesPeriod = fromDate == null || !rating.getDate().isBefore(fromDate);
            boolean matchesStars = stars == 0 || rating.getStars() == stars;
            if (matchesKeyword && matchesClass && matchesPeriod && matchesStars) filtered.add(rating);
        }
        updateSummary(filtered);
        populateTable(filtered);
        countLabel.setText("Showing " + filtered.size() + " of " + all.size() + " ratings"
                + (filtered.size() < all.size() ? "  (the summary above follows the filters)" : ""));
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
