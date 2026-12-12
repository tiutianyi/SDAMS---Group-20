package academy.student;

import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;

import academy.common.Page;
import academy.common.Theme;
import academy.common.UI;
import academy.data.DataStore;
import academy.data.Format;
import academy.model.Booking;
import academy.model.ClassInfo;
import academy.model.Session;

/** Book Classes: Book, View, Search, Reschedule, Cancel. */
public class BookClassesPage implements Page {

    private static final int BOOK_AHEAD_DAYS = PayAndBookDialog.BOOK_AHEAD_DAYS;

    private final String studentId;
    private JPanel root;

    /* available tab */
    private final JTextField aSearch = UI.textField(20);
    private final JComboBox<String> aDiscipline = UI.combo();
    private final DefaultTableModel aModel = UI.model("Date", "Time", "Class", "Discipline", "Instructor", "Venue", "Seats Left", "Price", "Status");
    private final JTable aTable = UI.table(aModel);
    private final List<Session> aShown = new ArrayList<>();

    /* my bookings tab */
    private final JTextField mSearch = UI.textField(20);
    private final JComboBox<String> mStatus = UI.combo();
    private final DefaultTableModel mModel = UI.model("Booking ID", "Date", "Time", "Class", "Instructor", "Price", "Status", "Payment");
    private final JTable mTable = UI.table(mModel);
    private final List<Booking> mShown = new ArrayList<>();
    private final JTabbedPane tabs = new JTabbedPane();

    public BookClassesPage(String studentId) {
        this.studentId = studentId;

        /* ----- Available classes tab ----- */
        aDiscipline.addItem("All Disciplines");
        for (String d : DataStore.disciplines()) aDiscipline.addItem(d);
        UI.onChange(aSearch, this::renderAvailable);
        UI.onSelect(aDiscipline, this::renderAvailable);
        JButton book = UI.button("Pay & Book Selected Class");
        book.addActionListener(e -> bookSelected());
        aTable.getColumnModel().getColumn(8).setCellRenderer(new UI.BadgeRenderer());
        UI.setColumnWidths(aTable, 100, 80, 190, 100, 130, 90, 80, 80, 90);

        JPanel aTop = new JPanel(new BorderLayout());
        aTop.setOpaque(false);
        aTop.add(UI.toolbar(UI.field("Search", aSearch), UI.field("Discipline", aDiscipline)), BorderLayout.WEST);
        aTop.add(UI.toolbar(UI.field(" ", book)), BorderLayout.EAST);
        JPanel available = tabPanel(aTop, aTable, "Showing classes for the next " + BOOK_AHEAD_DAYS + " days. You pay when you book; each session is charged separately.");

        /* ----- My bookings tab ----- */
        for (String s : new String[] { "All Status", "Booked", "Completed", "Cancelled" }) mStatus.addItem(s);
        UI.onChange(mSearch, this::renderMine);
        UI.onSelect(mStatus, this::renderMine);
        JButton view = UI.button("View", UI.Kind.SECONDARY);
        JButton reschedule = UI.button("Reschedule", UI.Kind.OUTLINE);
        JButton cancel = UI.button("Cancel Booking", UI.Kind.DANGER);
        view.addActionListener(e -> { Booking b = selectedBooking(); if (b != null) viewBooking(b); });
        reschedule.addActionListener(e -> { Booking b = selectedBooking(); if (b != null) reschedule(b); });
        cancel.addActionListener(e -> { Booking b = selectedBooking(); if (b != null) cancel(b); });
        mTable.getColumnModel().getColumn(6).setCellRenderer(new UI.BadgeRenderer());
        mTable.getColumnModel().getColumn(7).setCellRenderer(new UI.BadgeRenderer());

        JPanel mTop = new JPanel(new BorderLayout());
        mTop.setOpaque(false);
        mTop.add(UI.toolbar(UI.field("Search", mSearch), UI.field("Status", mStatus)), BorderLayout.WEST);
        mTop.add(UI.toolbar(UI.field(" ", view), UI.field(" ", reschedule), UI.field(" ", cancel)), BorderLayout.EAST);
        JPanel mine = tabPanel(mTop, mTable, "Only upcoming bookings can be rescheduled or cancelled.");

        tabs.setFont(Theme.bold(13));
        tabs.addTab("Available Classes", available);
        tabs.addTab("My Bookings", mine);

        root = UI.page("Book Classes", "Book, view, search, reschedule or cancel your classes.", tabs);
    }

    private JPanel tabPanel(JComponent top, JTable table, String hint) {
        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.setBackground(Theme.WHITE);
        p.setBorder(BorderFactory.createEmptyBorder(14, 6, 6, 6));
        p.add(top, BorderLayout.NORTH);
        p.add(UI.scroll(table), BorderLayout.CENTER);
        p.add(UI.subtitle(hint), BorderLayout.SOUTH);
        return p;
    }

    @Override public JComponent getComponent() { return root; }

    @Override
    public void refresh() {
        Billing.processInstructorCancellations(studentId);
        renderAvailable();
        renderMine();
    }

    private Booking myActiveBooking(String classId, LocalDate date) {
        return DataStore.bookings.stream().filter(b -> b.getStudentId().equals(studentId)
                && b.getClassId().equals(classId) && b.getSessionDate().equals(date)
                && b.getStatus().equals("Booked")).findFirst().orElse(null);
    }

    /* =============== Available =============== */

    private void renderAvailable() {
        String q = aSearch.getText().trim().toLowerCase();
        String disc = (String) aDiscipline.getSelectedItem();
        aModel.setRowCount(0);
        aShown.clear();
        LocalDate today = LocalDate.now();
        for (Session s : DataStore.sessionsBetween(today, today.plusDays(BOOK_AHEAD_DAYS))) {
            if (Billing.hasStarted(s)) continue;          // today's classes that already started are hidden
            ClassInfo c = s.getClassInfo();
            String instructor = DataStore.instructor(c.getInstructorId()).getName();
            if (disc != null && !disc.startsWith("All") && !c.getDiscipline().equals(disc)) continue;
            String text = (c.getName() + " " + instructor + " " + c.getVenue() + " " + c.getDiscipline() + " "
                    + Format.date(s.getDate())).toLowerCase();
            if (!q.isEmpty() && !text.contains(q)) continue;

            String status = Billing.cancelledByInstructor(c.getId(), s.getDate()) ? "Cancelled"
                    : myActiveBooking(c.getId(), s.getDate()) != null ? "Booked"
                    : s.getSeatsLeft() <= 0 ? "Full" : "Open";
            aShown.add(s);
            aModel.addRow(new Object[] { Format.date(s.getDate()), Format.time(c.getTime()), c.getName(), c.getDiscipline(),
                    instructor, c.getVenue(), s.getSeatsLeft() + " / " + c.getCapacity(), Format.rm(c.getSessionFee()), status });
        }
    }

    private void bookSelected() {
        int i = aTable.getSelectedRow();
        if (i < 0) { UI.error(root, "Please select a class to book."); return; }
        Session s = DataStore.session(aShown.get(i).getClassInfo(), aShown.get(i).getDate()); // fresh seat count
        ClassInfo c = s.getClassInfo();
        if (myActiveBooking(c.getId(), s.getDate()) != null) { UI.error(root, "You already booked this class."); return; }
        if (Billing.cancelledByInstructor(c.getId(), s.getDate())) {
            UI.error(root, "This session was cancelled by the instructor.\nReason: "
                    + Billing.instructorCancelReason(c.getId(), s.getDate()));
            return;
        }
        if (s.getSeatsLeft() <= 0) { UI.error(root, "Sorry, this class is full."); return; }

        // payment is required: the booking is only created after paying
        String ref = PayAndBookDialog.open(root, studentId, s);
        if (ref != null) {
            refresh();
            PaymentPage.showReceipt(root, ref);
        }
    }

    /* =============== My bookings =============== */

    private void renderMine() {
        String q = mSearch.getText().trim().toLowerCase();
        String st = (String) mStatus.getSelectedItem();
        List<Booking> rows = DataStore.bookings.stream().filter(b -> b.getStudentId().equals(studentId))
                .sorted(Comparator.comparing(Booking::getSessionDate).reversed()).collect(Collectors.toList());
        mModel.setRowCount(0);
        mShown.clear();
        for (Booking b : rows) {
            ClassInfo c = DataStore.classInfo(b.getClassId());
            String instructor = DataStore.instructor(c.getInstructorId()).getName();
            if (st != null && !st.startsWith("All") && !b.getDisplayStatus().equals(st)) continue;
            String text = (b.getId() + " " + c.getName() + " " + instructor + " " + c.getDiscipline()).toLowerCase();
            if (!q.isEmpty() && !text.contains(q)) continue;
            mShown.add(b);
            mModel.addRow(new Object[] { b.getId(), Format.date(b.getSessionDate()), Format.time(c.getTime()),
                    c.getName(), instructor, Format.rm(c.getSessionFee()), b.getDisplayStatus(), Billing.paymentStatus(b) });
        }
    }

    private Booking selectedBooking() {
        int i = mTable.getSelectedRow();
        if (i < 0) { UI.error(root, "Please select a booking first."); return null; }
        return mShown.get(i);
    }

    private void viewBooking(Booking b) {
        ClassInfo c = DataStore.classInfo(b.getClassId());
        JPanel body = UI.details("Booking ID", b.getId(), "Status", b.getDisplayStatus(), "Class", c.getName(),
                "Discipline", c.getDiscipline(), "Instructor", DataStore.instructor(c.getInstructorId()).getName(),
                "Date", Format.date(b.getSessionDate()),
                "Time", Format.time(c.getTime()) + " (" + c.getDurationMinutes() + " min)",
                "Venue", c.getVenue(), "Booked On", Format.date(b.getBookedOn()),
                "Price", Format.rm(Billing.priceOf(b)), "Payment", Billing.paymentStatus(b),
                "Payment Ref", Billing.paymentOf(b) == null ? "-" : Billing.paymentOf(b).getReference(),
                "Note", Billing.cancelledByInstructor(b.getClassId(), b.getSessionDate())
                        ? "Cancelled by instructor: " + Billing.instructorCancelReason(b.getClassId(), b.getSessionDate()) : "-");
        JButton close = UI.button("Close", UI.Kind.SECONDARY);
        JDialog d = UI.dialog(root, "Booking Details", body, close);
        close.addActionListener(e -> d.dispose());
        d.setVisible(true);
    }

    private void reschedule(Booking b) {
        if (!b.getDisplayStatus().equals("Booked")) { UI.error(root, "Only upcoming bookings can be rescheduled."); return; }
        if (Billing.hasStarted(DataStore.session(DataStore.classInfo(b.getClassId()), b.getSessionDate()))) {
            UI.error(root, "This class has already started, so it can no longer be rescheduled."); return;
        }
        ClassInfo c = DataStore.classInfo(b.getClassId());
        LocalDate today = LocalDate.now();

        // other upcoming dates of the same class with free seats that the student hasn't booked
        List<Session> options = DataStore.sessionsBetween(today, today.plusDays(BOOK_AHEAD_DAYS)).stream()
                .filter(s -> !Billing.hasStarted(s))
                .filter(s -> !Billing.cancelledByInstructor(s.getClassInfo().getId(), s.getDate()))
                .filter(s -> s.getClassInfo().getId().equals(c.getId()) && !s.getDate().equals(b.getSessionDate())
                        && s.getSeatsLeft() > 0 && myActiveBooking(c.getId(), s.getDate()) == null)
                .collect(Collectors.toList());
        if (options.isEmpty()) { UI.error(root, "There are no other dates available for this class."); return; }

        JComboBox<String> pick = UI.combo();
        pick.setPreferredSize(new Dimension(320, 34));
        for (Session s : options) pick.addItem(Format.date(s.getDate()) + ", " + Format.time(c.getTime())
                + "  (" + s.getSeatsLeft() + " seats left)");

        JPanel body = new JPanel(new BorderLayout(0, 12));
        body.add(UI.subtitle("Current: " + c.getName() + " on " + Format.date(b.getSessionDate())), BorderLayout.NORTH);
        body.add(UI.field("Choose a new date", pick), BorderLayout.CENTER);
        JButton close = UI.button("Close", UI.Kind.SECONDARY);
        JButton save = UI.button("Save New Date");
        JDialog d = UI.dialog(root, "Reschedule Booking", body, close, save);
        close.addActionListener(e -> d.dispose());
        save.addActionListener(e -> {
            LocalDate newDate = options.get(pick.getSelectedIndex()).getDate();
            b.setSessionDate(newDate);
            DataStore.saveBookings();
            d.dispose();
            refresh();
            UI.info(root, "Booking " + b.getId() + " moved to " + Format.date(newDate) + ".");
        });
        d.setVisible(true);
    }

    private void cancel(Booking b) {
        if (!b.getDisplayStatus().equals("Booked")) { UI.error(root, "Only upcoming bookings can be cancelled."); return; }
        if (Billing.hasStarted(DataStore.session(DataStore.classInfo(b.getClassId()), b.getSessionDate()))) {
            UI.error(root, "This class has already started, so it can no longer be cancelled."); return;
        }
        String cls = DataStore.className(b.getClassId());
        boolean paid = "Paid".equals(Billing.paymentStatus(b));
        if (!UI.confirm(root, "Cancel " + cls + " on " + Format.date(b.getSessionDate()) + "?\n"
                + (paid ? Format.rm(Billing.priceOf(b)) + " will be refunded to you.\n" : "")
                + "Your seat will be released to other students.")) return;
        double refunded = Billing.cancel(b);
        refresh();
        UI.info(root, "Booking " + b.getId() + " cancelled."
                + (refunded > 0 ? "\nRefund of " + Format.rm(refunded) + " recorded in Manage Payment." : ""));
    }
}
