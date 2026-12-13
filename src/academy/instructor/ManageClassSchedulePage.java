package academy.instructor;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

import academy.common.Page;
import academy.common.Theme;
import academy.common.UI;
import academy.data.DataStore;
import academy.model.ClassInfo;
import academy.model.Instructor;
import academy.model.Session;
import academy.data.Format;

public class ManageClassSchedulePage implements Page {

    private static final String CALENDAR = "Calendar";
    private static final String LIST = "List";
    private static final String UPCOMING = "Upcoming";
    private static final String AVAILABLE = "Available";
    private static final String CANCELLED = "Cancelled";

    private static final Color NAVY = new Color(24, 29, 91);
    private static final Color BLUE = new Color(82, 123, 245);
    private static final Color PALE = new Color(246, 248, 253);
    private static final Color BORDER = new Color(224, 230, 242);
    private static final Color RED = new Color(211, 65, 76);

    private final Instructor instructor;
    private JPanel root;
    private final InstructorCalendarPanel calendar;
    private final JComboBox<String> styleFilter = UI.combo();
    private final JComboBox<String> statusFilter = UI.combo();
    private final JTextField searchField = new JTextField(18);

    private final DefaultTableModel model = new DefaultTableModel(
            new Object[] { "Date", "Time", "Class ID", "Class Name", "Style", "Students", "Seats Left", "Status" }, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };

    private final JTable table = new JTable(model);
    private final List<Session> shownSessions = new ArrayList<>();
    private final JPanel calendarView = new JPanel(new BorderLayout(0, 12));
    private final JPanel listView = new JPanel(new BorderLayout(0, 12));
    private final JPanel contentPanel = new JPanel(new BorderLayout());
    private final JButton calendarButton = UI.button("Calendar");
    private final JButton listButton = UI.button("List");
    private final JLabel resultLabel = UI.subtitle("");
    private String currentView = CALENDAR;
    private final DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd MMM yyyy");

    public ManageClassSchedulePage(Instructor instructor) {
        this.instructor = instructor;
        calendar = new InstructorCalendarPanel(instructor.getId(), date -> refreshSessions());
        setupFilters();
        setupTable();
        setupCalendarView();
        setupListView();
        setupPage();
        refresh();
    }

    private void setupFilters() {
        styleFilter.addItem("All Styles");
        for (String style : DataStore.disciplines()) styleFilter.addItem(style);
        statusFilter.addItem(UPCOMING);
        statusFilter.addItem(AVAILABLE);
        statusFilter.addItem(CANCELLED);
        styleFilter.addActionListener(e -> refreshSessions());
        statusFilter.addActionListener(e -> refreshSessions());
        searchField.setFont(Theme.font(13));
        UI.styleInput(searchField);
        searchField.addActionListener(e -> refreshSessions());
        calendarButton.addActionListener(e -> switchView(CALENDAR));
        listButton.addActionListener(e -> switchView(LIST));
    }

    private void setupTable() {
        table.setRowHeight(38);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        table.getTableHeader().setFont(Theme.bold(12));
        table.getTableHeader().setReorderingAllowed(false);
        table.setFont(Theme.font(12));
        UI.setColumnWidths(table, 105, 85, 80, 180, 110, 90, 85, 100);
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 1 && table.getSelectedRow() >= 0) viewSelectedSession();
            }
        });
    }

    private void setupCalendarView() {
        calendarView.setOpaque(false);
        JPanel calendarContainer = new JPanel(new BorderLayout());
        calendarContainer.setOpaque(false);
        calendarContainer.add(calendar, BorderLayout.CENTER);
        JPanel tableContainer = new JPanel(new BorderLayout(0, 8));
        tableContainer.setOpaque(false);
        JLabel heading = new JLabel("Classes on Selected Date");
        heading.setFont(Theme.bold(15));
        heading.setForeground(Theme.DARKER_BLUE);
        tableContainer.add(heading, BorderLayout.NORTH);
        tableContainer.add(UI.scroll(table), BorderLayout.CENTER);
        tableContainer.add(resultLabel, BorderLayout.SOUTH);
        calendarView.add(calendarContainer, BorderLayout.NORTH);
        calendarView.add(tableContainer, BorderLayout.CENTER);
    }

    private void setupListView() {
        listView.setOpaque(false);
        JLabel heading = new JLabel("Upcoming Classes");
        heading.setFont(Theme.bold(16));
        heading.setForeground(Theme.DARKER_BLUE);
        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);
        top.add(heading, BorderLayout.NORTH);
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        filters.setOpaque(false);
        filters.add(UI.field("Search by Class ID / Name", searchField));
        filters.add(UI.field("Style", styleFilter));
        filters.add(UI.field("Status", statusFilter));
        JButton searchButton = UI.button("Search");
        searchButton.addActionListener(e -> refreshSessions());
        JButton clearButton = UI.button("Clear", UI.Kind.SECONDARY);
        clearButton.addActionListener(e -> clearFilters());
        filters.add(searchButton);
        filters.add(clearButton);
        top.add(filters, BorderLayout.SOUTH);
        JPanel tablePanel = new JPanel(new BorderLayout(0, 8));
        tablePanel.setOpaque(false);
        tablePanel.add(top, BorderLayout.NORTH);
        tablePanel.add(UI.scroll(table), BorderLayout.CENTER);
        tablePanel.add(resultLabel, BorderLayout.SOUTH);
        listView.add(tablePanel, BorderLayout.CENTER);
    }

    private void clearFilters() {
        searchField.setText("");
        styleFilter.setSelectedIndex(0);
        statusFilter.setSelectedItem(UPCOMING);
        refreshSessions();
    }

    private void setupPage() {
        JPanel header = new JPanel(new BorderLayout(10, 8));
        header.setOpaque(false);
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        left.add(calendarButton);
        left.add(listButton);
        JButton addButton = UI.button("+ Add New Class");
        addButton.addActionListener(e -> addClass());
        header.add(left, BorderLayout.WEST);
        header.add(addButton, BorderLayout.EAST);
        contentPanel.setOpaque(false);
        contentPanel.add(calendarView, BorderLayout.CENTER);
        JPanel body = new JPanel(new BorderLayout(0, 15));
        body.setOpaque(false);
        body.add(header, BorderLayout.NORTH);
        body.add(contentPanel, BorderLayout.CENTER);
        root = UI.page("Manage Class Schedule",
                "View your weekly recurring classes, manage class details and monitor session availability.", body);
        updateViewButtons();
    }

    private void switchView(String view) {
        currentView = view;
        contentPanel.removeAll();
        contentPanel.add(CALENDAR.equals(view) ? calendarView : listView, BorderLayout.CENTER);
        updateViewButtons();
        refreshSessions();
        contentPanel.revalidate();
        contentPanel.repaint();
    }

    private void updateViewButtons() {
        calendarButton.setEnabled(!CALENDAR.equals(currentView));
        listButton.setEnabled(!LIST.equals(currentView));
    }

    @Override public JComponent getComponent() { return root; }

    @Override public void refresh() {
        calendar.refreshCalendar();
        refreshSessions();
    }

    private void refreshSessions() {
        model.setRowCount(0);
        shownSessions.clear();
        LocalDate today = LocalDate.now();
        LocalDate from = CALENDAR.equals(currentView) ? calendar.getSelectedDate() : today;
        LocalDate to = CALENDAR.equals(currentView) ? from : today.plusDays(90);
        List<Session> sessions = DataStore.sessionsBetween(from, to).stream()
                .filter(s -> s.getClassInfo().getInstructorId().equals(instructor.getId()))
                .sorted(Comparator.comparing(Session::getDate).thenComparing(s -> s.getClassInfo().getTime()))
                .collect(Collectors.toList());
        String selectedStyle = (String) styleFilter.getSelectedItem();
        String selectedStatus = (String) statusFilter.getSelectedItem();
        String keyword = searchField.getText().trim().toLowerCase();
        for (Session session : sessions) {
            ClassInfo c = session.getClassInfo();
            LocalDate date = session.getDate();
            boolean cancelled = CancelledSessionStore.isCancelled(c.getId(), date);
            boolean upcoming = !date.isBefore(today);
            boolean available = upcoming && !cancelled && session.getSeatsLeft() > 0;
            if (!"All Styles".equals(selectedStyle) && !c.getDiscipline().equals(selectedStyle)) continue;
            if (!keyword.isEmpty() && !c.getId().toLowerCase().contains(keyword)
                    && !c.getName().toLowerCase().contains(keyword)) continue;
            if (UPCOMING.equals(selectedStatus) && !upcoming) continue;
            if (AVAILABLE.equals(selectedStatus) && !available) continue;
            if (CANCELLED.equals(selectedStatus) && !cancelled) continue;
            if (cancelled && !CANCELLED.equals(selectedStatus)) continue;
            shownSessions.add(session);
            String status = cancelled ? CANCELLED : session.getSeatsLeft() > 0 ? "Available" : "Fully Booked";
            model.addRow(new Object[] { date.format(dateFormat), c.getTime(), c.getId(), c.getName(),
                    c.getDiscipline(), session.getBookedCount() + " / " + c.getCapacity(), session.getSeatsLeft(), status });
        }
        resultLabel.setText("Showing " + shownSessions.size() + " session(s)");
        if (CALENDAR.equals(currentView)) calendar.refreshCalendar();
    }

    private Session getSelectedSession() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UI.error(root, "Please select a class session first.");
            return null;
        }
        return shownSessions.get(table.convertRowIndexToModel(row));
    }

    private void viewSelectedSession() {
        Session session = getSelectedSession();
        if (session == null) return;
        showClassDetailsDialog(session);
    }

    // -------------------- Class Details dialog --------------------

    private void showClassDetailsDialog(Session session) {
        Window owner = SwingUtilities.getWindowAncestor(root);
        JDialog dialog = new JDialog(owner, "Class Details", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setResizable(false);
        dialog.setContentPane(buildDetailsContent(dialog, session));
        dialog.pack();
        dialog.setMinimumSize(new Dimension(700, 480));
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }

    private JPanel buildDetailsContent(JDialog dialog, Session session) {
        ClassInfo c = session.getClassInfo();
        boolean cancelled = CancelledSessionStore.isCancelled(c.getId(), session.getDate());
        String reason = CancelledSessionStore.getReason(c.getId(), session.getDate());

        JPanel rootPanel = new JPanel(new BorderLayout(0, 0));
        rootPanel.setBackground(Color.WHITE);

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setBackground(NAVY);
        top.setBorder(new EmptyBorder(20, 26, 18, 22));
        JLabel title = new JLabel(c.getName());
        title.setFont(Theme.bold(22));
        title.setForeground(Color.WHITE);
        JLabel discipline = new JLabel(c.getDiscipline());
        discipline.setFont(Theme.font(12));
        discipline.setForeground(new Color(220, 228, 255));
        JPanel idRow = new JPanel(new BorderLayout(10, 0));
        idRow.setOpaque(false);
        JLabel idLabel = new JLabel("Class ID: " + c.getId());
        idLabel.setFont(Theme.bold(12));
        idLabel.setForeground(Color.WHITE);
        JButton deleteButton = dangerButton("Delete Class");
        deleteButton.setToolTipText("Delete this recurring class");
        deleteButton.addActionListener(e -> {
            if (deleteClass(c, dialog)) dialog.dispose();
        });
        idRow.add(idLabel, BorderLayout.WEST);
        idRow.add(deleteButton, BorderLayout.EAST);
        top.add(title);
        top.add(Box.createVerticalStrut(4));
        top.add(discipline);
        top.add(Box.createVerticalStrut(12));
        top.add(idRow);

        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setBackground(Color.WHITE);
        body.setBorder(new EmptyBorder(22, 26, 20, 26));

        JLabel section = new JLabel("CLASS INFORMATION");
        section.setFont(Theme.bold(11));
        section.setForeground(new Color(105, 119, 151));
        body.add(section, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(0, 3, 10, 10));   // 3 columns keeps the window short enough for laptop screens
        grid.setBackground(Color.WHITE);
        addDetailCard(grid, "Class ID", c.getId());
        addDetailCard(grid, "Class Name", c.getName());
        addDetailCard(grid, "Discipline / Style", c.getDiscipline());
        addDetailCard(grid, "Class Days", c.getSchedule());
        addDetailCard(grid, "Session Date", session.getDate().format(dateFormat));
        addDetailCard(grid, "Time", c.getTime().toString());
        addDetailCard(grid, "Duration", c.getDurationMinutes() + " minutes");
        addDetailCard(grid, "Students", session.getBookedCount() + " / " + c.getCapacity());
        addDetailCard(grid, "Seats Left", String.valueOf(session.getSeatsLeft()));
        addDetailCard(grid, "Fee per Session", String.format("RM %.2f", c.getSessionFee()));
        addDetailCard(grid, "Venue", c.getVenue());
        addDetailCard(grid, "Session Status", cancelled ? "Cancelled" : "Scheduled");
        JPanel middle = new JPanel(new BorderLayout(0, 14));
        middle.setOpaque(false);
        middle.add(grid, BorderLayout.NORTH);
        middle.add(buildRoster(session, cancelled), BorderLayout.CENTER);
        body.add(middle, BorderLayout.CENTER);

        if (cancelled && reason != null && !reason.isBlank()) {
            JLabel reasonLabel = new JLabel("Cancellation reason: " + reason);
            reasonLabel.setFont(Theme.font(12));
            reasonLabel.setForeground(RED);
            body.add(reasonLabel, BorderLayout.SOUTH);
        }

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        footer.setBackground(PALE);
        footer.setBorder(new EmptyBorder(14, 20, 14, 20));
        JButton editButton = UI.button("Edit / Reschedule");
        JButton sessionButton = UI.button(cancelled ? "Restore Session" : "Cancel Session", UI.Kind.SECONDARY);
        editButton.addActionListener(e -> {
            editClass(c, dialog, session);
        });
        sessionButton.addActionListener(e -> {
            if (cancelled) restoreSession(session, dialog);
            else cancelSession(session, dialog);
        });
        footer.add(sessionButton);
        footer.add(editButton);

        rootPanel.add(top, BorderLayout.NORTH);
        rootPanel.add(body, BorderLayout.CENTER);
        rootPanel.add(footer, BorderLayout.SOUTH);
        return rootPanel;
    }

    /**
     * The students who booked this session. For a session that has already happened, the attendance
     * the Attendance Officer marked is shown too.
     */
    private JPanel buildRoster(Session session, boolean cancelled) {
        ClassInfo c = session.getClassInfo();
        LocalDate day = session.getDate();
        // for a cancelled session, show the students who had booked (they were refunded)
        List<String> ids = cancelled
                ? DataStore.bookings.stream().filter(b -> b.getClassId().equals(c.getId()) && b.getSessionDate().equals(day))
                        .map(academy.model.Booking::getStudentId).distinct().collect(Collectors.toList())
                : academy.attendance.AttendanceSessions.expectedStudents(c, day);
        boolean past = day.isBefore(LocalDate.now())
                || (day.equals(LocalDate.now()) && !c.getTime().isAfter(java.time.LocalTime.now()));

        DefaultTableModel m = UI.model("Student ID", "Name", "Phone", cancelled ? "Payment" : past ? "Attendance" : "Booking");
        int present = 0, absent = 0, late = 0, notMarked = 0;
        for (String id : ids) {
            String status = "Booked";
            if (past) {
                academy.model.AttendanceRecord rec = DataStore.attendance.stream()
                        .filter(a -> a.getClassId().equals(c.getId()) && a.getDate().equals(day) && a.getStudentId().equals(id))
                        .findFirst().orElse(null);
                status = rec == null ? "Not Marked" : rec.getStatus();
                if (rec == null) notMarked++;
                else if ("Present".equals(status)) present++;
                else if ("Absent".equals(status)) absent++;
                else late++;
            }
            academy.model.Student st = DataStore.student(id);
            if (cancelled) {   // show what happened to the student's payment (Refunded, or No Refund if they had cancelled themselves)
                academy.model.Booking bk = DataStore.bookings.stream().filter(x -> x.getClassId().equals(c.getId())
                        && x.getSessionDate().equals(day) && x.getStudentId().equals(id)).findFirst().orElse(null);
                status = bk == null ? "-" : academy.student.Billing.paymentStatus(bk);
            }
            m.addRow(new Object[] { id, st.getName(), Format.orDash(st.getPhone()), status });
        }
        JTable t = UI.table(m);
        t.getColumnModel().getColumn(3).setCellRenderer(new UI.BadgeRenderer());
        UI.setColumnWidths(t, 80, 200, 120, 110);
        JScrollPane sp = UI.scroll(t);
        sp.setPreferredSize(new Dimension(520, Math.min(4, Math.max(ids.size(), 1)) * 34 + 40));

        String heading = (past ? "STUDENTS & ATTENDANCE" : "BOOKED STUDENTS") + "  (" + ids.size() + ")";
        JLabel title = new JLabel(heading);
        title.setFont(Theme.bold(11));
        title.setForeground(new Color(105, 119, 151));
        String summary;
        if (ids.isEmpty()) summary = "No students have booked this session yet.";
        else if (cancelled) summary = "This session was cancelled. Students who had a booking were refunded.";
        else if (past) summary = present + " present, " + late + " late, " + absent + " absent"
                + (notMarked > 0 ? ", " + notMarked + " not marked yet by the Attendance Officer" : "") + ".";
        else summary = "Attendance will appear here after the class, once the Attendance Officer marks it.";
        JLabel note = new JLabel(summary);
        note.setFont(Theme.font(12));
        note.setForeground(Theme.GRAY);

        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setOpaque(false);
        panel.add(title, BorderLayout.NORTH);
        panel.add(ids.isEmpty() ? new JLabel(" ") : sp, BorderLayout.CENTER);
        panel.add(note, BorderLayout.SOUTH);
        return panel;
    }

    private void addDetailCard(JPanel parent, String labelText, String valueText) {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(PALE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER), new EmptyBorder(9, 12, 9, 12)));
        JLabel label = new JLabel(labelText.toUpperCase());
        label.setFont(Theme.bold(10));
        label.setForeground(new Color(112, 124, 151));
        JLabel value = new JLabel(valueText);
        value.setFont(Theme.bold(13));
        value.setForeground(NAVY);
        card.add(label);
        card.add(Box.createVerticalStrut(4));
        card.add(value);
        parent.add(card);
    }

    private JButton dangerButton(String text) {
        JButton button = new JButton(text);
        button.setFont(Theme.bold(12));
        button.setForeground(Color.WHITE);
        button.setBackground(RED);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    // -------------------- Form checks --------------------

    /** @return what is wrong with the form, or null if it can be saved */
    private String formProblem(ClassForm form) {
        if (form.getClassName().isEmpty()) return "Please enter the class name.";
        if (form.getDiscipline().isEmpty()) return "Please enter the discipline (e.g. Karate).";
        if (form.getVenue().isEmpty()) return "Please enter the venue (e.g. Dojo A).";
        List<DayOfWeek> days = form.getSelectedDays();
        if (days.isEmpty()) return "Please select at least one class day.";

        LocalTime time;
        try { time = LocalTime.parse(form.getTime()); }
        catch (Exception e) { return "Start time must be in 24-hour HH:MM format, e.g. 18:00."; }
        if (time.isBefore(LocalTime.of(6, 0)) || time.isAfter(LocalTime.of(22, 0)))
            return "Classes can only start between 06:00 and 22:00.";

        int duration, capacity;
        double fee;
        try { duration = Integer.parseInt(form.getDuration()); }
        catch (NumberFormatException e) { return "Duration must be a whole number of minutes, e.g. 90."; }
        if (duration < 30 || duration > 240) return "Duration must be between 30 and 240 minutes.";
        try { capacity = Integer.parseInt(form.getCapacity()); }
        catch (NumberFormatException e) { return "Capacity must be a whole number, e.g. 12."; }
        if (capacity < 1 || capacity > 100) return "Capacity must be between 1 and 100 students.";
        try { fee = Double.parseDouble(form.getFee()); }
        catch (NumberFormatException e) { return "Fee per session must be a number, e.g. 30.00."; }
        if (fee < 0 || fee > 1000) return "Fee per session must be between RM 0 and RM 1000.";

        // capacity cannot go below seats already booked in an upcoming session
        if (form.editing != null) {
            int maxBooked = 0;
            // same window students can book in, so capacity never drops below bookings already made
            for (Session sess : DataStore.sessionsBetween(LocalDate.now(), LocalDate.now().plusDays(academy.student.PayAndBookDialog.BOOK_AHEAD_DAYS))) {
                if (sess.getClassInfo().getId().equals(form.editing.getId())) maxBooked = Math.max(maxBooked, sess.getBookedCount());
            }
            if (capacity < maxBooked)
                return "Capacity cannot be less than " + maxBooked + ", because an upcoming session already has " + maxBooked + " bookings.";
        }

        // clash check: same venue, or same instructor, on the same day at an overlapping time
        LocalTime end = time.plusMinutes(duration);
        for (ClassInfo other : DataStore.classes) {
            if (form.editing != null && other.getId().equals(form.editing.getId())) continue;
            boolean sameDay = other.getDays().stream().anyMatch(days::contains);
            boolean overlap = time.isBefore(other.getTime().plusMinutes(other.getDurationMinutes())) && other.getTime().isBefore(end);
            if (!sameDay || !overlap) continue;
            if (other.getVenue().equalsIgnoreCase(form.getVenue()))
                return form.getVenue() + " is already used by " + other.getName() + " (" + other.getSchedule() + ").\n"
                        + "Please choose another venue, day or time.";
            if (other.getInstructorId().equals(instructor.getId()))
                return "You already teach " + other.getName() + " at that time (" + other.getSchedule() + ").";
        }
        return null;
    }

    // -------------------- Add / Edit form --------------------

    private void addClass() {
        ClassForm form = new ClassForm(null);
        if (!showClassFormDialog(form, "Add New Class", "Create Class")) return;
        try {
            List<DayOfWeek> days = form.getSelectedDays();
            String id = DataStore.nextId(DataStore.classes.stream().map(ClassInfo::getId)
                    .collect(Collectors.toList()), "C", 3);
            ClassInfo newClass = new ClassInfo(id, form.getClassName(), form.getDiscipline(), instructor.getId(),
                    days, LocalTime.parse(form.getTime()), Integer.parseInt(form.getDuration()),
                    Integer.parseInt(form.getCapacity()), Double.parseDouble(form.getFee()),
                    form.getVenue(), new ArrayList<>());
            DataStore.classes.add(newClass);
            DataStore.saveClasses();
            refresh();
            UI.info(root, "New class added successfully.");
        } catch (Exception ex) {
            UI.error(root, "Invalid information. Please check all fields.");
        }
    }

    private boolean showClassFormDialog(ClassForm form, String title, String actionText) {
        Window owner = SwingUtilities.getWindowAncestor(root);
        JDialog dialog = new JDialog(owner, title, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setResizable(false);

        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(Color.WHITE);
        JPanel heading = new JPanel();
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        heading.setBackground(NAVY);
        heading.setBorder(new EmptyBorder(22, 28, 20, 28));
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(Theme.bold(22));
        titleLabel.setForeground(Color.WHITE);
        JLabel subtitleLabel = new JLabel("Fields marked with * are required. Select one or more class days.");
        subtitleLabel.setFont(Theme.font(12));
        subtitleLabel.setForeground(new Color(225, 231, 255));
        heading.add(titleLabel);
        heading.add(Box.createVerticalStrut(6));
        heading.add(subtitleLabel);

        JPanel formHolder = new JPanel(new BorderLayout());
        formHolder.setBackground(Color.WHITE);
        formHolder.setBorder(new EmptyBorder(20, 28, 18, 28));
        formHolder.add(form, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        footer.setBackground(PALE);
        footer.setBorder(new EmptyBorder(14, 22, 14, 22));
        JButton cancelButton = UI.button("Cancel", UI.Kind.SECONDARY);
        JButton saveButton = UI.button(actionText);
        final boolean[] confirmed = { false };
        cancelButton.addActionListener(e -> dialog.dispose());
        saveButton.addActionListener(e -> {
            String problem = formProblem(form);   // FIX: tell the instructor exactly what is wrong
            if (problem != null) {
                UI.error(dialog, problem);
                return;
            }
            confirmed[0] = true;
            dialog.dispose();
        });
        footer.add(cancelButton);
        footer.add(saveButton);
        content.add(heading, BorderLayout.NORTH);
        content.add(formHolder, BorderLayout.CENTER);
        content.add(footer, BorderLayout.SOUTH);
        dialog.setContentPane(content);
        dialog.getRootPane().setDefaultButton(saveButton);
        dialog.pack();
        dialog.setSize(720, Math.max(620, dialog.getHeight()));
        dialog.setMinimumSize(new Dimension(680, 600));
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
        return confirmed[0];
    }

    /** The details dialog stays open while the edit dialog is displayed. */
    private void editClass(ClassInfo oldClass, JDialog detailsDialog, Session selectedSession) {
        ClassForm form = new ClassForm(oldClass);
        if (!showClassFormDialog(form, "Edit Class / Reschedule", "Save Changes")) {
            // Cancel only closes the edit dialog. Rebuild and keep the original details open.
            detailsDialog.setContentPane(buildDetailsContent(detailsDialog, selectedSession));
            detailsDialog.pack();
            detailsDialog.setLocationRelativeTo(SwingUtilities.getWindowAncestor(root));
            return;
        }
        // FIX: students may have paid for sessions on days the class will no longer run
        List<DayOfWeek> newDays = form.getSelectedDays();
        List<academy.model.Booking> affected = DataStore.bookings.stream()
                .filter(b -> b.getClassId().equals(oldClass.getId()) && "Booked".equals(b.getStatus())
                        && !b.getSessionDate().isBefore(LocalDate.now())
                        && !newDays.contains(b.getSessionDate().getDayOfWeek()))
                .collect(Collectors.toList());
        if (!affected.isEmpty() && !UI.confirm(detailsDialog, affected.size() + " upcoming booking(s) are on days this class will no longer run.\n"
                + "They will be cancelled and the students refunded. Continue?")) {
            detailsDialog.setContentPane(buildDetailsContent(detailsDialog, selectedSession));
            detailsDialog.pack();
            return;
        }
        try {
            List<DayOfWeek> days = form.getSelectedDays();
            ClassInfo updated = new ClassInfo(oldClass.getId(), form.getClassName(), form.getDiscipline(),
                    instructor.getId(), days, LocalTime.parse(form.getTime()),
                    Integer.parseInt(form.getDuration()), Integer.parseInt(form.getCapacity()),
                    Double.parseDouble(form.getFee()), form.getVenue(), oldClass.getStudentIds());
            int index = DataStore.classes.indexOf(oldClass);
            if (index >= 0) {
                DataStore.classes.set(index, updated);
                DataStore.saveClasses();
                for (academy.model.Booking b : affected) academy.student.Billing.cancel(b);   // cancel + refund
                if (!affected.isEmpty()) UI.info(root, affected.size() + " booking(s) were cancelled and refunded.");
                refresh();
                // Keep details visible and update it with the saved class information.
                Session refreshedSession = new Session(updated, selectedSession.getDate(),
                        DataStore.bookedCount(updated.getId(), selectedSession.getDate()));
                detailsDialog.setContentPane(buildDetailsContent(detailsDialog, refreshedSession));
                detailsDialog.pack();
                detailsDialog.setLocationRelativeTo(SwingUtilities.getWindowAncestor(root));
            }
        } catch (Exception ex) {
            UI.error(detailsDialog, "Unable to save changes. Please check the entered values.");
        }
    }

    // -------------------- Session cancellation / restoration --------------------

    private void cancelSession(Session session, JDialog detailsDialog) {
        ClassInfo c = session.getClassInfo();
        String reason = askCancelReason(detailsDialog, session);
        if (reason == null) return;
        long count = DataStore.bookings.stream().filter(b -> b.getClassId().equals(c.getId())
                && b.getSessionDate().equals(session.getDate()) && "Booked".equals(b.getStatus())).count();
        CancelledSessionStore.cancel(c.getId(), session.getDate(), reason.trim());
        // refund the booked students straight away (not only when they next log in)
        academy.student.Billing.processInstructorCancellations("");
        UI.info(detailsDialog, "Session cancelled." + (count > 0 ? " " + count + " student(s) have been refunded." : ""));
        refresh();
        Session updatedSession = new Session(c, session.getDate(), DataStore.bookedCount(c.getId(), session.getDate()));
        detailsDialog.setContentPane(buildDetailsContent(detailsDialog, updatedSession));
        detailsDialog.pack();
        detailsDialog.setLocationRelativeTo(SwingUtilities.getWindowAncestor(root));
    }

    /** Styled dialog asking why the session is cancelled. Returns the reason, or null if the instructor went back. */
    private String askCancelReason(JDialog owner, Session session) {
        ClassInfo c = session.getClassInfo();
        JComboBox<String> reasonBox = UI.combo();
        for (String r : new String[] { "Instructor is unwell", "Public holiday", "Venue unavailable / maintenance",
                "Instructor has an emergency", "Other (type below)" }) reasonBox.addItem(r);
        JTextField other = UI.textField(26);
        other.setEnabled(false);
        reasonBox.addActionListener(e -> other.setEnabled(reasonBox.getSelectedIndex() == reasonBox.getItemCount() - 1));

        int booked = session.getBookedCount();
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 10));
        form.setOpaque(false);
        form.add(UI.details("Class", c.getName(), "Date", session.getDate().format(dateFormat),
                "Booked students", String.valueOf(booked)));
        form.add(UI.field("Reason *", reasonBox));
        form.add(UI.field("Other reason", other));
        if (booked > 0) {
            JLabel warn = new JLabel("<html>The " + booked + " booked student(s) will be refunded automatically.</html>");
            warn.setFont(Theme.font(12));
            warn.setForeground(RED);
            form.add(warn);
        }

        JButton back = UI.button("Back", UI.Kind.SECONDARY);
        JButton confirm = UI.button("Cancel Session", UI.Kind.DANGER);
        JDialog d = UI.dialog(owner, "Cancel Class Session", form, back, confirm);
        final String[] result = { null };
        back.addActionListener(e -> d.dispose());
        confirm.addActionListener(e -> {
            boolean isOther = reasonBox.getSelectedIndex() == reasonBox.getItemCount() - 1;
            String text = isOther ? other.getText().trim() : String.valueOf(reasonBox.getSelectedItem());
            if (text.isEmpty()) { UI.error(d, "Please type the reason."); return; }
            result[0] = text;
            d.dispose();
        });
        d.setVisible(true);
        return result[0];
    }

    private void restoreSession(Session session, JDialog detailsDialog) {
        if (!UI.confirm(detailsDialog, "Restore this cancelled class session?")) return;
        ClassInfo c = session.getClassInfo();
        CancelledSessionStore.restore(c.getId(), session.getDate());
        refresh();
        Session updatedSession = new Session(c, session.getDate(), DataStore.bookedCount(c.getId(), session.getDate()));
        detailsDialog.setContentPane(buildDetailsContent(detailsDialog, updatedSession));
        detailsDialog.pack();
        detailsDialog.setLocationRelativeTo(SwingUtilities.getWindowAncestor(root));
    }

    // -------------------- Delete recurring class --------------------

    private boolean deleteClass(ClassInfo selected, JDialog detailsDialog) {
        boolean hasBookings = DataStore.bookings.stream().anyMatch(b -> b.getClassId().equals(selected.getId()));
        if (hasBookings) {
            UI.error(detailsDialog,
                    "This class cannot be deleted because students have existing bookings.\n\n"
                    + "Please use Edit / Reschedule or contact the administrator to manage the bookings.");
            return false;
        }
        int choice = JOptionPane.showConfirmDialog(detailsDialog,
                "Are you sure you want to delete '" + selected.getName() + "'?\n\n"
                + "This will remove the entire weekly recurring class schedule and cannot be undone.",
                "Confirm Delete Class", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) return false;
        DataStore.classes.remove(selected);
        DataStore.saveClasses();
        refresh();
        UI.info(root, "Class deleted successfully.");
        return true;
    }

    // -------------------- Form component --------------------

    private static class ClassForm extends JPanel {
        private final JTextField nameField = new JTextField(20);
        private final JComboBox<String> disciplineBox = UI.combo();   // editable: pick or type a new style
        private final JComboBox<String> timeBox = UI.combo();
        private final JComboBox<String> durationBox = UI.combo();
        private final JTextField capacityField = new JTextField(20);
        private final JTextField feeField = new JTextField(20);
        private final JComboBox<String> venueBox = UI.combo();        // editable: pick or type a new venue
        private final JCheckBox[] dayBoxes = {
                new JCheckBox("Monday"), new JCheckBox("Tuesday"), new JCheckBox("Wednesday"),
                new JCheckBox("Thursday"), new JCheckBox("Friday"), new JCheckBox("Saturday"),
                new JCheckBox("Sunday")
        };

        final ClassInfo editing;   // null when adding a new class

        ClassForm(ClassInfo existing) {
            this.editing = existing;
            setLayout(new GridBagLayout());
            setBackground(Color.WHITE);
            for (JTextField field : Arrays.asList(nameField, capacityField, feeField)) {
                UI.styleInput(field);
                field.setPreferredSize(new Dimension(230, 38));
                field.setFont(Theme.font(13));
            }
            fillChoices(existing);
            for (JComboBox<String> box : Arrays.asList(disciplineBox, timeBox, durationBox, venueBox)) {
                box.setPreferredSize(new Dimension(230, 38));
                box.setFont(Theme.font(13));
            }
            int row = 0;
            addField("Class Name", nameField, row++);
            addField("Discipline / Style", disciplineBox, row++);

            JLabel daysLabel = requiredLabel("Class Days");
            GridBagConstraints labelGbc = constraints(0, row);
            labelGbc.anchor = GridBagConstraints.NORTHWEST;
            labelGbc.insets = new Insets(12, 0, 5, 18);
            add(daysLabel, labelGbc);
            JPanel daysPanel = new JPanel(new GridLayout(0, 2, 8, 8));
            daysPanel.setBackground(PALE);
            daysPanel.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(BORDER), new EmptyBorder(12, 14, 12, 14)));
            for (JCheckBox box : dayBoxes) {
                box.setFont(Theme.font(12));
                box.setForeground(Theme.DARKER_BLUE);
                box.setBackground(PALE);
                box.setFocusPainted(false);
                daysPanel.add(box);
            }
            GridBagConstraints daysGbc = constraints(1, row++);
            daysGbc.fill = GridBagConstraints.HORIZONTAL;
            daysGbc.weightx = 1;
            daysGbc.insets = new Insets(8, 0, 8, 0);
            add(daysPanel, daysGbc);

            addField("Start Time", timeBox, row++);
            addField("Duration", durationBox, row++);
            addField("Capacity", capacityField, row++);
            addField("Fee per Session (RM)", feeField, row++);
            addField("Venue", venueBox, row++);
            GridBagConstraints filler = constraints(0, row);
            filler.gridwidth = 2;
            filler.weighty = 1;
            add(Box.createVerticalGlue(), filler);

            if (existing == null) {
                timeBox.setSelectedItem("18:00");
                durationBox.setSelectedItem(durationLabel(90));
                disciplineBox.setSelectedItem("");
                venueBox.setSelectedItem("");
                capacityField.setText("12");
                feeField.setText("30.00");
            } else {
                nameField.setText(existing.getName());
                disciplineBox.setSelectedItem(existing.getDiscipline());
                timeBox.setSelectedItem(existing.getTime().toString());
                durationBox.setSelectedItem(durationLabel(existing.getDurationMinutes()));
                capacityField.setText(String.valueOf(existing.getCapacity()));
                feeField.setText(String.format("%.2f", existing.getSessionFee()));
                venueBox.setSelectedItem(existing.getVenue());
                for (JCheckBox box : dayBoxes) {
                    DayOfWeek day = DayOfWeek.valueOf(box.getText().toUpperCase());
                    box.setSelected(existing.getDays().contains(day));
                }
            }
        }

        /** Fills the dropdowns: times every 30 minutes, durations, and the disciplines / venues already in use. */
        private void fillChoices(ClassInfo existing) {
            for (int h = 6; h <= 22; h++) {
                timeBox.addItem(String.format("%02d:00", h));
                if (h < 22) timeBox.addItem(String.format("%02d:30", h));
            }
            for (int m = 30; m <= 240; m += 15) durationBox.addItem(durationLabel(m));
            if (existing != null) {
                String t = existing.getTime().toString();
                if (((DefaultComboBoxModel<String>) timeBox.getModel()).getIndexOf(t) < 0) timeBox.addItem(t);
                String d = durationLabel(existing.getDurationMinutes());
                if (((DefaultComboBoxModel<String>) durationBox.getModel()).getIndexOf(d) < 0) durationBox.addItem(d);
            }
            java.util.Set<String> disciplines = new java.util.TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            disciplines.addAll(Arrays.asList("Karate", "Taekwondo", "Muay Thai", "Krav Maga", "Judo", "Boxing",
                    "Brazilian Jiu-Jitsu", "Wing Chun"));
            DataStore.classes.forEach(c -> disciplines.add(c.getDiscipline()));
            java.util.Set<String> venues = new java.util.TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            venues.addAll(Arrays.asList("Dojo A", "Dojo B", "Ring Room"));
            DataStore.classes.forEach(c -> venues.add(c.getVenue()));
            disciplineBox.addItem("");
            disciplines.forEach(disciplineBox::addItem);
            venueBox.addItem("");
            venues.forEach(venueBox::addItem);
            disciplineBox.setEditable(true);
            venueBox.setEditable(true);
            disciplineBox.setToolTipText("Choose a style, or type a new one");
            venueBox.setToolTipText("Choose a venue, or type a new one");
        }

        private static String durationLabel(int minutes) {
            return minutes + " minutes";
        }

        /** Text typed in an editable dropdown, matched to an existing choice so "karate" becomes "Karate". */
        private static String chosen(JComboBox<String> box) {
            Object v = box.isEditable() ? box.getEditor().getItem() : box.getSelectedItem();
            String text = v == null ? "" : v.toString().trim().replaceAll("\\s+", " ");
            for (int i = 0; i < box.getItemCount(); i++) {
                if (box.getItemAt(i).equalsIgnoreCase(text)) return box.getItemAt(i);
            }
            return text;
        }

        private void addField(String text, JComponent field, int row) {
            GridBagConstraints labelGbc = constraints(0, row);
            labelGbc.anchor = GridBagConstraints.WEST;
            labelGbc.insets = new Insets(8, 0, 8, 18);
            add(requiredLabel(text), labelGbc);
            GridBagConstraints fieldGbc = constraints(1, row);
            fieldGbc.fill = GridBagConstraints.HORIZONTAL;
            fieldGbc.weightx = 1;
            fieldGbc.insets = new Insets(8, 0, 8, 0);
            add(field, fieldGbc);
        }

        private GridBagConstraints constraints(int x, int y) {
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.gridx = x;
            gbc.gridy = y;
            return gbc;
        }

        private JLabel requiredLabel(String text) {
            JLabel label = new JLabel("<html>" + text + " <span style='color:#D3414C'>*</span></html>");
            label.setFont(Theme.bold(12));
            label.setForeground(Theme.DARKER_BLUE);
            return label;
        }

        boolean isFormValid() {
            try {
                if (getClassName().isEmpty() || getDiscipline().isEmpty() || getVenue().isEmpty()) return false;
                LocalTime.parse(getTime());
                int duration = Integer.parseInt(getDuration());
                int capacity = Integer.parseInt(getCapacity());
                double fee = Double.parseDouble(getFee());
                return duration > 0 && capacity > 0 && fee >= 0;
            } catch (Exception ex) {
                return false;
            }
        }

        List<DayOfWeek> getSelectedDays() {
            List<DayOfWeek> selected = new ArrayList<>();
            for (JCheckBox box : dayBoxes) {
                if (box.isSelected()) selected.add(DayOfWeek.valueOf(box.getText().toUpperCase()));
            }
            return selected;
        }

        String getClassName() { return nameField.getText().trim(); }
        String getDiscipline() { return chosen(disciplineBox); }
        String getTime() { return String.valueOf(timeBox.getSelectedItem()); }
        String getDuration() { return String.valueOf(durationBox.getSelectedItem()).replace(" minutes", "").trim(); }
        String getCapacity() { return capacityField.getText().trim(); }
        String getFee() { return feeField.getText().trim(); }
        String getVenue() { return chosen(venueBox); }
    }
}
