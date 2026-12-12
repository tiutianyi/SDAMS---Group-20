package academy.student;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.table.DefaultTableModel;

import academy.common.Page;
import academy.common.Theme;
import academy.common.UI;
import academy.data.DataStore;
import academy.data.Format;
import academy.model.ClassInfo;
import academy.model.Instructor;
import academy.model.Rating;

/** Instructor Rating: Add, View. Students can rate instructors of classes they have completed. */
public class InstructorRatingPage implements Page {

    private final String studentId;
    private JPanel root;
    private final JPanel instructorCards = UI.cardRow(3);
    private final DefaultTableModel model = UI.model("Rating ID", "Date", "Instructor", "Class", "Rating", "Comment");
    private final JTable table = UI.table(model);
    private final List<Rating> shown = new ArrayList<>();

    public InstructorRatingPage(String studentId) {
        this.studentId = studentId;

        JButton add = UI.button("+ Add Rating");
        JButton view = UI.button("View", UI.Kind.SECONDARY);
        add.addActionListener(e -> openAdd());
        view.addActionListener(e -> {
            int i = table.getSelectedRow();
            if (i < 0) { UI.error(root, "Please select a rating first."); return; }
            viewRating(shown.get(i));
        });
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.getSelectedRow() >= 0) viewRating(shown.get(table.getSelectedRow()));
            }
        });
        StarRenderer stars = new StarRenderer();
        table.getColumnModel().getColumn(4).setCellRenderer(stars);
        UI.setColumnWidths(table, 80, 100, 140, 180, 110, 340);

        JLabel myTitle = new JLabel("My Ratings");
        myTitle.setFont(Theme.bold(15));
        myTitle.setForeground(Theme.DARKER_BLUE);
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        bar.add(myTitle, BorderLayout.WEST);
        bar.add(UI.toolbar(view, add), BorderLayout.EAST);

        JPanel north = new JPanel(new BorderLayout(0, 18));
        north.setOpaque(false);
        north.add(instructorCards, BorderLayout.NORTH);
        north.add(bar, BorderLayout.SOUTH);

        JPanel body = new JPanel(new BorderLayout(0, 12));
        body.setOpaque(false);
        body.add(north, BorderLayout.NORTH);
        body.add(UI.scroll(table), BorderLayout.CENTER);
        body.add(UI.subtitle("Tip: click an instructor card to see all of their ratings."), BorderLayout.SOUTH);

        root = UI.page("Instructor Rating", "Rate the instructors of classes you have attended and view instructor ratings.", body);
    }

    @Override public JComponent getComponent() { return root; }

    @Override
    public void refresh() {
        /* instructor cards with average rating (from all students) */
        instructorCards.removeAll();
        for (Instructor in : DataStore.instructors) instructorCards.add(instructorCard(in));
        instructorCards.revalidate();
        instructorCards.repaint();

        /* my ratings */
        model.setRowCount(0);
        shown.clear();
        DataStore.ratings.stream().filter(r -> r.getStudentId().equals(studentId))
                .sorted(Comparator.comparing(Rating::getDate).thenComparing(Rating::getId).reversed())
                .forEach(r -> {
                    shown.add(r);
                    model.addRow(new Object[] { r.getId(), Format.date(r.getDate()), DataStore.instructor(r.getInstructorId()).getName(),
                            DataStore.className(r.getClassId()), r.getStars(), Format.orDash(r.getComment()) });
                });
    }

    private JPanel instructorCard(Instructor in) {
        List<Rating> rs = ratingsOf(in.getId());
        double avg = rs.stream().mapToInt(Rating::getStars).average().orElse(0);

        JPanel card = new JPanel(new GridLayout(4, 1, 0, 2));
        card.setBackground(Theme.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createCompoundBorder(new MatteBorder(1, 0, 1, 1, Theme.LIGHT_BLUE), new MatteBorder(0, 5, 0, 0, Theme.LATE)),
                new EmptyBorder(12, 14, 12, 14)));
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JLabel spec = new JLabel(in.getSpeciality());
        spec.setFont(Theme.font(12));
        spec.setForeground(Theme.GRAY);
        JLabel name = new JLabel(in.getName());
        name.setFont(Theme.bold(18));
        name.setForeground(Theme.DARKER_BLUE);
        JLabel starIcons = new JLabel(Format.stars((int) Math.round(avg)));
        starIcons.setFont(Theme.symbol(16));
        starIcons.setForeground(Theme.LATE);
        JLabel avgText = new JLabel(rs.isEmpty() ? "-" : String.format("%.1f", avg));
        avgText.setFont(Theme.bold(15));
        avgText.setForeground(Theme.LATE);
        JPanel stars = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        stars.setOpaque(false);
        stars.add(starIcons);
        stars.add(Box.createHorizontalStrut(8));
        stars.add(avgText);
        JLabel count = new JLabel(rs.size() + (rs.size() == 1 ? " rating" : " ratings") + "  \u00B7  click to view");
        count.setFont(Theme.font(11));
        count.setForeground(Theme.GRAY);
        card.add(spec); card.add(name); card.add(stars); card.add(count);

        card.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { viewInstructor(in); }
        });
        return card;
    }

    private List<Rating> ratingsOf(String instructorId) {
        return DataStore.ratings.stream().filter(r -> r.getInstructorId().equals(instructorId)).collect(Collectors.toList());
    }

    /** Classes this student has completed at least once. */
    /**
     * Classes this student really joined: the Attendance Officer marked them
     * Present or Late at least once. Absent-only classes do not count.
     */
    private List<ClassInfo> attendedClasses() {
        Set<String> ids = DataStore.attendance.stream()
                .filter(a -> a.getStudentId().equals(studentId) && !"Absent".equals(a.getStatus()))
                .map(a -> a.getClassId()).collect(Collectors.toSet());
        return DataStore.classes.stream().filter(c -> ids.contains(c.getId())).collect(Collectors.toList());
    }

    private boolean alreadyRated(String classId) {
        return DataStore.ratings.stream().anyMatch(r -> r.getStudentId().equals(studentId) && r.getClassId().equals(classId));
    }

    /* ---------------- Add ---------------- */

    private void openAdd() {
        List<ClassInfo> attended = attendedClasses();
        if (attended.isEmpty()) {
            UI.error(root, "You can only rate the instructor of a class you have joined.\n"
                    + "A class counts once the Attendance Officer marks you Present or Late.");
            return;
        }
        // one rating per class
        List<ClassInfo> classes = attended.stream().filter(c -> !alreadyRated(c.getId())).collect(Collectors.toList());
        if (classes.isEmpty()) {
            UI.info(root, "You have already rated the instructors of all the classes you joined.\nThank you!");
            return;
        }

        JComboBox<ClassInfo> cls = UI.combo();
        cls.setPreferredSize(new Dimension(380, 34));
        for (ClassInfo c : classes) cls.addItem(c);
        JLabel instructor = new JLabel();
        instructor.setFont(Theme.bold(14));
        JLabel note = UI.subtitle("<html><div style='width:280px'>Only classes you joined (marked Present or Late) and have not rated yet are listed.</div></html>");

        StarPicker picker = new StarPicker();
        JTextArea comment = new JTextArea(4, 30);
        comment.setLineWrap(true);
        comment.setWrapStyleWord(true);
        comment.setFont(Theme.font(13));
        JScrollPane cs = new JScrollPane(comment);
        cs.setBorder(BorderFactory.createLineBorder(Theme.BLUE_GRAY));
        cs.setPreferredSize(new Dimension(380, 96));

        Runnable update = () -> {
            ClassInfo c = (ClassInfo) cls.getSelectedItem();
            instructor.setText(DataStore.instructor(c.getInstructorId()).getName());
        };
        cls.addActionListener(e -> update.run());
        update.run();

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0; g.weightx = 1; g.fill = GridBagConstraints.HORIZONTAL; g.insets = new Insets(5, 0, 5, 0);
        form.add(UI.field("Class Attended", cls), g);
        form.add(UI.field("Instructor", instructor), g);
        form.add(UI.field("Your Rating (click the stars)", picker), g);
        form.add(UI.field("Comment", cs), g);
        form.add(note, g);

        JButton cancel = UI.button("Cancel", UI.Kind.SECONDARY);
        JButton submit = UI.button("Submit Rating");
        JDialog d = UI.dialog(root, "Add Rating", form, cancel, submit);
        cancel.addActionListener(e -> d.dispose());
        submit.addActionListener(e -> {
            if (picker.getValue() == 0) { UI.error(d, "Please choose 1 to 5 stars."); return; }
            if (comment.getText().trim().length() > 300) { UI.error(d, "Comment is too long (max 300 characters)."); return; }
            ClassInfo c = (ClassInfo) cls.getSelectedItem();
            if (alreadyRated(c.getId())) { UI.error(d, "You have already rated this class."); return; }
            DataStore.ratings.add(new Rating(DataStore.nextRatingId(), studentId, c.getInstructorId(), c.getId(),
                    picker.getValue(), comment.getText().trim(), LocalDate.now()));
            DataStore.saveRatings();
            d.dispose();
            refresh();
            UI.info(root, "Thank you! Your rating was submitted.");
        });
        d.setVisible(true);
    }

    /* ---------------- View ---------------- */

    private void viewRating(Rating r) {
        JPanel body = UI.details("Rating ID", r.getId(), "Instructor", DataStore.instructor(r.getInstructorId()).getName(),
                "Class", DataStore.className(r.getClassId()), "Rating", r.getStars() + " / 5 stars",
                "Comment", Format.orDash(r.getComment()), "Date", Format.date(r.getDate()));
        JButton close = UI.button("Close", UI.Kind.SECONDARY);
        JDialog d = UI.dialog(root, "Rating Details", body, close);
        close.addActionListener(e -> d.dispose());
        d.setVisible(true);
    }

    private void viewInstructor(Instructor in) {
        DefaultTableModel m = UI.model("Date", "Class", "Rating", "Comment");
        ratingsOf(in.getId()).stream().sorted(Comparator.comparing(Rating::getDate).reversed()).forEach(r ->
                m.addRow(new Object[] { Format.date(r.getDate()), DataStore.className(r.getClassId()), r.getStars(),
                        Format.orDash(r.getComment()) }));
        JTable t = UI.table(m);
        t.getColumnModel().getColumn(2).setCellRenderer(new StarRenderer());
        UI.setColumnWidths(t, 100, 170, 100, 300);
        JScrollPane sp = UI.scroll(t);
        sp.setPreferredSize(new Dimension(640, 220));
        JButton close = UI.button("Close", UI.Kind.SECONDARY);
        JDialog d = UI.dialog(root, in.getName() + " - Ratings", sp, close);
        close.addActionListener(e -> d.dispose());
        d.setVisible(true);
    }

    /* ---------------- star widgets ---------------- */

    /** Shows a number of stars in a table cell. */
    private static class StarRenderer extends javax.swing.table.DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
            super.getTableCellRendererComponent(t, v, s, false, r, c);
            setText(v instanceof Integer ? Format.stars((Integer) v) : String.valueOf(v));
            setForeground(Theme.LATE);
            setFont(Theme.symbol(16));
            setBorder(new EmptyBorder(0, 10, 0, 10));
            if (!s) setBackground(Theme.WHITE);
            return this;
        }
    }

    /** Five clickable stars. */
    private static class StarPicker extends JPanel {
        private int value;
        private final JLabel[] stars = new JLabel[5];

        StarPicker() {
            super(new FlowLayout(FlowLayout.LEFT, 2, 0));
            setOpaque(false);
            for (int i = 0; i < 5; i++) {
                final int v = i + 1;
                JLabel l = new JLabel("\u2605");
                l.setFont(Theme.symbol(30));
                l.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                l.addMouseListener(new MouseAdapter() {
                    @Override public void mouseClicked(MouseEvent e) { value = v; paint(v); }
                    @Override public void mouseEntered(MouseEvent e) { paint(v); }
                    @Override public void mouseExited(MouseEvent e) { paint(value); }
                });
                stars[i] = l;
                add(l);
            }
            paint(0);
        }

        private void paint(int n) {
            for (int i = 0; i < 5; i++) stars[i].setForeground(i < n ? Theme.LATE : Theme.BLUE_GRAY);
        }

        int getValue() { return value; }
    }
}
