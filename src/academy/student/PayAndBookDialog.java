package academy.student;

import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;

import academy.common.Theme;
import academy.common.UI;
import academy.data.DataStore;
import academy.data.Format;
import academy.model.ClassInfo;
import academy.model.Payment;
import academy.model.Session;

/**
 * "Pay & Book" window used by both Book Classes and Manage Payment.
 * The student picks a class, ticks one or more upcoming sessions, chooses a payment
 * method and pays. The bookings are only created after payment.
 */
public final class PayAndBookDialog {

    /** Students can book up to about 3 months ahead (into next year when it is late in the year). */
    public static final int BOOK_AHEAD_DAYS = 90;

    private PayAndBookDialog() { }

    /**
     * @param preselected a session to tick first (from Book Classes), or null
     * @return the payment reference, or null if the student cancelled
     */
    public static String open(Component parent, String studentId, Session preselected) {
        JComboBox<ClassInfo> classCombo = UI.combo();
        classCombo.setPreferredSize(new Dimension(300, 34));
        for (ClassInfo c : DataStore.classes) classCombo.addItem(c);
        if (preselected != null) classCombo.setSelectedItem(preselected.getClassInfo());

        DefaultTableModel m = new DefaultTableModel(new String[] { "Pay", "Date", "Time", "Seats Left", "Price" }, 0) {
            @Override public Class<?> getColumnClass(int c) { return c == 0 ? Boolean.class : Object.class; }
            @Override public boolean isCellEditable(int r, int c) { return c == 0; }
        };
        JTable t = UI.table(m);
        t.getColumnModel().getColumn(0).setCellRenderer(t.getDefaultRenderer(Boolean.class));
        t.getColumnModel().getColumn(0).setCellEditor(t.getDefaultEditor(Boolean.class));
        UI.setColumnWidths(t, 50, 130, 100, 100, 100);
        JScrollPane sp = UI.scroll(t);
        sp.setPreferredSize(new Dimension(560, 220));

        JComboBox<String> method = UI.combo();
        for (String s : Payment.METHODS) method.addItem(s);
        method.setPreferredSize(new Dimension(240, 34));

        JLabel total = new JLabel();
        total.setFont(Theme.bold(22));
        total.setForeground(Theme.DARKER_BLUE);
        JLabel info = UI.subtitle(" ");

        /* receipt picture (proof of payment) */
        java.io.File[] receipt = new java.io.File[1];
        JLabel receiptName = UI.subtitle("No picture uploaded yet");
        JLabel receiptPreview = new JLabel();
        receiptPreview.setPreferredSize(new Dimension(70, 70));
        receiptPreview.setBorder(BorderFactory.createLineBorder(Theme.LIGHT_BLUE));
        receiptPreview.setHorizontalAlignment(SwingConstants.CENTER);
        JButton upload = UI.button("Upload Receipt Picture", UI.Kind.OUTLINE);
        JButton pay = UI.button("Pay & Book");
        List<Session> rows = new ArrayList<>();

        upload.addActionListener(e -> {
            java.io.File f = ReceiptImages.choose(upload);
            if (f == null) return;
            receipt[0] = f;
            receiptName.setText(f.getName() + "  (" + Math.max(1, f.length() / 1024) + " KB)");
            receiptName.setForeground(Theme.PRESENT);
            try {
                receiptPreview.setIcon(ReceiptImages.thumbnail(javax.imageio.ImageIO.read(f), 66, 66));
            } catch (java.io.IOException ex) {
                receiptPreview.setIcon(null);
            }
        });

        Runnable recalc = () -> {
            ClassInfo c = (ClassInfo) classCombo.getSelectedItem();
            int count = 0;
            for (int i = 0; i < m.getRowCount(); i++) if (Boolean.TRUE.equals(m.getValueAt(i, 0))) count++;
            double sum = c == null ? 0 : count * c.getSessionFee();
            total.setText(Format.rm(sum) + "   (" + count + " class" + (count == 1 ? "" : "es") + ")");
            pay.setEnabled(count > 0);
        };

        Runnable load = () -> {
            if (t.isEditing()) t.getCellEditor().cancelCellEditing();
            ClassInfo c = (ClassInfo) classCombo.getSelectedItem();
            LocalDate today = LocalDate.now();
            rows.clear();
            rows.addAll(DataStore.sessionsBetween(today, today.plusDays(BOOK_AHEAD_DAYS)).stream()
                    .filter(s -> s.getClassInfo().getId().equals(c.getId()))
                    .filter(s -> !Billing.hasStarted(s))
                    .filter(s -> !Billing.cancelledByInstructor(s.getClassInfo().getId(), s.getDate()))
                    .filter(s -> s.getSeatsLeft() > 0 && !Billing.alreadyBooked(studentId, c.getId(), s.getDate()))
                    .collect(Collectors.toList()));
            m.setRowCount(0);
            for (Session s : rows) {
                boolean tick = preselected != null && preselected.getClassInfo().getId().equals(c.getId())
                        && preselected.getDate().equals(s.getDate());
                m.addRow(new Object[] { tick, Format.date(s.getDate()), Format.time(c.getTime()),
                        Billing.seatsText(s), Format.rm(c.getSessionFee()) });
            }
            info.setText(rows.isEmpty() ? "No available sessions for this class (all booked or full)."
                    : c.getName() + " with " + DataStore.instructor(c.getInstructorId()).getName() + ", "
                      + c.getVenue() + ". " + Format.rm(c.getSessionFee()) + " per session.");
            recalc.run();
        };
        m.addTableModelListener(e -> recalc.run());
        classCombo.addActionListener(e -> load.run());
        load.run();

        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.setOpaque(false);
        top.add(UI.field("Class", classCombo), BorderLayout.NORTH);
        top.add(info, BorderLayout.CENTER);
        top.add(UI.subtitle("<html>Tick the sessions you want to book. You must pay and upload your receipt before the booking is confirmed.<br>"
                + "Bookings are non-refundable, but you can reschedule or change class before the class starts.</html>"),
                BorderLayout.SOUTH);

        JPanel payRow = new JPanel(new BorderLayout());
        payRow.setOpaque(false);
        payRow.add(UI.field("Payment Method", method), BorderLayout.WEST);
        payRow.add(UI.field("Total to Pay", total), BorderLayout.EAST);

        JPanel receiptText = new JPanel(new GridLayout(2, 1, 0, 4));
        receiptText.setOpaque(false);
        receiptText.add(UI.toolbar(upload));
        receiptText.add(receiptName);
        JPanel receiptRow = new JPanel(new BorderLayout(12, 0));
        receiptRow.setOpaque(false);
        receiptRow.setBorder(BorderFactory.createEmptyBorder(1, 1, 1, 1));   // keeps the preview's left line visible
        receiptRow.add(receiptPreview, BorderLayout.WEST);
        receiptRow.add(receiptText, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(0, 12));
        bottom.setOpaque(false);
        bottom.add(payRow, BorderLayout.NORTH);
        bottom.add(UI.field("Payment Receipt * (picture of your bank / e-wallet / counter receipt)", receiptRow), BorderLayout.SOUTH);

        JPanel body = new JPanel(new BorderLayout(0, 12));
        body.add(top, BorderLayout.NORTH);
        body.add(sp, BorderLayout.CENTER);
        body.add(bottom, BorderLayout.SOUTH);

        String[] result = new String[1];
        JButton cancel = UI.button("Cancel", UI.Kind.SECONDARY);
        JDialog d = UI.dialog(parent, "Pay & Book Classes", body, cancel, pay);
        cancel.addActionListener(e -> d.dispose());
        pay.addActionListener(e -> {
            if (t.isEditing()) t.getCellEditor().stopCellEditing();
            ClassInfo c = (ClassInfo) classCombo.getSelectedItem();
            List<Session> chosen = new ArrayList<>();
            for (int i = 0; i < m.getRowCount(); i++) {
                if (Boolean.TRUE.equals(m.getValueAt(i, 0))) chosen.add(DataStore.session(c, rows.get(i).getDate()));
            }
            if (chosen.isEmpty()) { UI.error(d, "Please tick at least one session."); return; }
            String problem = ReceiptImages.validate(receipt[0]);
            if (problem != null) { UI.error(d, problem + "\nPlease upload a picture of your payment receipt as proof."); return; }
            if (chosen.stream().anyMatch(s -> s.getSeatsLeft() <= 0 || Billing.hasStarted(s))) {
                UI.error(d, "Sorry, one of the sessions is now full or has already started. Please choose again.");
                load.run();
                return;
            }
            double sum = chosen.size() * c.getSessionFee();
            if (!UI.confirm(d, "Pay " + Format.rm(sum) + " by " + method.getSelectedItem() + " and book "
                    + chosen.size() + " session(s) of " + c.getName() + "?")) return;
            try {
                result[0] = Billing.payAndBook(studentId, chosen, (String) method.getSelectedItem(), receipt[0]);
            } catch (java.io.IOException ex) {
                UI.error(d, "Could not save the receipt picture: " + ex.getMessage());
                return;
            } catch (IllegalStateException ex) {   // a session became full while the dialog was open
                UI.error(d, "Sorry, " + ex.getMessage() + "\nPlease choose again.");
                load.run();
                return;
            }
            d.dispose();
        });
        d.setVisible(true);
        return result[0];
    }
}
