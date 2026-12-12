package academy.student;

import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;

import academy.common.Theme;
import academy.common.UI;
import academy.data.DataStore;
import academy.data.Format;
import academy.model.Booking;
import academy.model.ClassInfo;
import academy.model.Session;

/**
 * Reschedule / change class and cancel actions for a student's booking.
 * Used by both Book Classes (My Bookings) and Manage Payment, so the rules are the same everywhere:
 *   - only upcoming bookings that have not started can be changed or cancelled
 *   - cancelling is NOT refunded
 *   - a booking can be moved to another session of the same class, or to another class
 *     that costs the same or less (no refund of the difference)
 */
public final class BookingActions {

    private BookingActions() { }

    /** @return an error message if this booking can no longer be changed or cancelled, otherwise null */
    public static String notChangeable(Booking b) {
        if (b == null) return "This payment is not linked to a booking.";
        if (!"Booked".equals(b.getDisplayStatus())) return "Only upcoming bookings can be changed or cancelled.";
        ClassInfo c = DataStore.classInfo(b.getClassId());
        if (c != null && Billing.hasStarted(DataStore.session(c, b.getSessionDate())))
            return "This class has already started, so it can no longer be changed or cancelled.";
        return null;
    }

    /* ============================ Cancel (no refund) ============================ */

    /** @return true if the booking was cancelled */
    public static boolean cancel(Component parent, Booking b) {
        String problem = notChangeable(b);
        if (problem != null) { UI.error(parent, problem); return false; }
        String cls = DataStore.className(b.getClassId());
        boolean ok = UI.confirm(parent, "Cancel " + cls + " on " + Format.date(b.getSessionDate()) + "?\n\n"
                + "Bookings are NON-REFUNDABLE: the " + Format.rm(Billing.paidFor(b)) + " you paid will not be refunded.\n"
                + "Tip: use Reschedule / Change Class instead to move to another session or class for free.\n\n"
                + "Cancel this booking anyway?");
        if (!ok) return false;
        Billing.cancelByStudent(b);
        UI.info(parent, "Booking " + b.getId() + " cancelled. Your seat has been released (no refund).");
        return true;
    }

    /* ======================= Reschedule / change class ======================= */

    /** @return true if the booking was moved */
    public static boolean reschedule(Component parent, Booking b) {
        String problem = notChangeable(b);
        if (problem != null) { UI.error(parent, problem); return false; }

        ClassInfo current = DataStore.classInfo(b.getClassId());
        double paid = Billing.paidFor(b);

        JComboBox<ClassInfo> classCombo = UI.combo();
        classCombo.setPreferredSize(new Dimension(380, 34));
        for (ClassInfo c : DataStore.classes) classCombo.addItem(c);
        classCombo.setSelectedItem(current);
        classCombo.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                Object text = v;
                if (v instanceof ClassInfo) {
                    ClassInfo c = (ClassInfo) v;
                    text = c.getName() + "  (" + Format.rm(c.getSessionFee()) + ")" + (c.getSessionFee() > paid + 0.001 ? "  - costs more" : "");
                }
                return super.getListCellRendererComponent(l, text, i, s, f);
            }
        });

        DefaultTableModel m = UI.model("Date", "Time", "Seats Left", "Price", "Available");
        JTable t = UI.table(m);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.getColumnModel().getColumn(4).setCellRenderer(new UI.BadgeRenderer());
        UI.setColumnWidths(t, 120, 90, 90, 90, 200);
        JScrollPane sp = UI.scroll(t);
        sp.setPreferredSize(new Dimension(560, 220));
        JLabel note = UI.subtitle(" ");
        List<Session> rows = new ArrayList<>();

        Runnable load = () -> {
            ClassInfo c = (ClassInfo) classCombo.getSelectedItem();
            rows.clear();
            m.setRowCount(0);
            LocalDate today = LocalDate.now();
            for (Session s : DataStore.sessionsBetween(today, today.plusDays(PayAndBookDialog.BOOK_AHEAD_DAYS))) {
                if (!s.getClassInfo().getId().equals(c.getId()) || Billing.hasStarted(s)) continue;
                String why = Billing.changeProblem(b, s);
                rows.add(s);
                m.addRow(new Object[] { Format.date(s.getDate()), Format.time(c.getTime()),
                        s.getSeatsLeft() + " / " + c.getCapacity(), Format.rm(c.getSessionFee()),
                        why == null ? "Open" : shortReason(why) });
            }
            boolean pricier = c.getSessionFee() > paid + 0.001;
            note.setText(pricier ? c.getName() + " costs more than you paid (" + Format.rm(paid) + "). Please book it separately."
                    : "Pick a session marked Open. No extra payment; the price difference is not refunded.");
            note.setForeground(pricier ? Theme.ABSENT : Theme.GRAY);
        };
        classCombo.addActionListener(e -> load.run());
        load.run();

        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.setOpaque(false);
        top.add(UI.subtitle("Current: " + current.getName() + " on " + Format.date(b.getSessionDate()) + ", "
                + Format.time(current.getTime()) + "   (paid " + Format.rm(paid) + ")"), BorderLayout.NORTH);
        top.add(UI.field("Change to class", classCombo), BorderLayout.CENTER);
        JPanel body = new JPanel(new BorderLayout(0, 10));
        body.add(top, BorderLayout.NORTH);
        body.add(sp, BorderLayout.CENTER);
        body.add(note, BorderLayout.SOUTH);

        boolean[] done = new boolean[1];
        JButton close = UI.button("Close", UI.Kind.SECONDARY);
        JButton save = UI.button("Change Booking");
        JDialog d = UI.dialog(parent, "Reschedule / Change Class", body, close, save);
        close.addActionListener(e -> d.dispose());
        save.addActionListener(e -> {
            int i = t.getSelectedRow();
            if (i < 0) { UI.error(d, "Please select a new session."); return; }
            Session target = DataStore.session(rows.get(i).getClassInfo(), rows.get(i).getDate());   // fresh seat count
            String why = Billing.changeProblem(b, target);
            if (why != null) { UI.error(d, why); return; }
            if (!UI.confirm(d, "Move your booking to " + target.getClassInfo().getName() + " on "
                    + Format.date(target.getDate()) + ", " + Format.time(target.getClassInfo().getTime()) + "?")) return;
            Billing.changeBooking(b, target);
            done[0] = true;
            d.dispose();
            UI.info(parent, "Booking " + b.getId() + " moved to " + target.getClassInfo().getName() + " on "
                    + Format.date(target.getDate()) + ".");
        });
        d.setVisible(true);
        return done[0];
    }

    private static String shortReason(String why) {
        if (why.startsWith("This is your current")) return "Current booking";
        if (why.contains("full")) return "Full";
        if (why.contains("already booked")) return "Already booked";
        if (why.contains("cancelled by the instructor")) return "Cancelled";
        if (why.contains("costs")) return "Costs more";
        return "Not available";
    }
}
