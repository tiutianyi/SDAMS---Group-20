package academy.student;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.util.ArrayList;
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
import academy.data.Format;
import academy.model.Booking;
import academy.model.ClassInfo;
import academy.model.Payment;

/**
 * Manage Payment: Add, Search, View.
 * Students pay per class session: choose unpaid bookings, pay them together, view the receipt.
 */
public class PaymentPage implements Page {

    private final String studentId;
    private JPanel root;
    private final JLabel cTotal, cSessions, cRefunded, cCount;
    private final JTextField search = UI.textField(16);
    private final JComboBox<Object> fClass = UI.combo();
    private final JComboBox<String> fStatus = UI.combo();
    private final DefaultTableModel model = UI.model("Payment ID", "Date Paid", "Reference", "Class", "Session Date",
            "Method", "Amount", "Status", "Booking", "Receipt");
    private final JTable table = UI.table(model);
    private final List<Payment> shown = new ArrayList<>();

    public PaymentPage(String studentId) {
        this.studentId = studentId;

        JPanel cards = UI.cardRow(4);
        cTotal = UI.statCard(cards, "Total Paid (after refunds)", Theme.MAIN_BLUE);
        cSessions = UI.statCard(cards, "Classes Paid", Theme.PRESENT);
        cRefunded = UI.statCard(cards, "Total Refunded", Theme.ABSENT);
        cCount = UI.statCard(cards, "Payment Transactions", Theme.LATE);

        fClass.addItem("All Classes");
        for (ClassInfo c : DataStore.classes) fClass.addItem(c);
        for (String s : new String[] { "All Status", Payment.PAID, Payment.NO_REFUND, Payment.REFUNDED, Payment.REFUND }) fStatus.addItem(s);
        UI.onChange(search, this::refresh);
        UI.onSelect(fClass, this::refresh);
        UI.onSelect(fStatus, this::refresh);

        // payments are added when booking (Book Classes > Pay & Book); here students manage the paid bookings
        JButton view = UI.button("View Receipt", UI.Kind.SECONDARY);
        JButton reschedule = UI.button("Reschedule / Change Class", UI.Kind.OUTLINE);
        JButton cancel = UI.button("Cancel Booking", UI.Kind.DANGER);
        reschedule.addActionListener(e -> {
            Booking b = selectedBooking();
            if (b != null && BookingActions.reschedule(root, b)) refresh();
        });
        cancel.addActionListener(e -> {
            Booking b = selectedBooking();
            if (b != null && BookingActions.cancel(root, b)) refresh();
        });
        view.addActionListener(e -> {
            int i = table.getSelectedRow();
            if (i < 0) { UI.error(root, "Please select a payment first."); return; }
            showReceipt(root, shown.get(i).getReference());
        });
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.getSelectedRow() >= 0) showReceipt(root, shown.get(table.getSelectedRow()).getReference());
            }
        });
        table.getColumnModel().getColumn(7).setCellRenderer(new UI.BadgeRenderer());
        table.getColumnModel().getColumn(8).setCellRenderer(new UI.BadgeRenderer());
        UI.setColumnWidths(table, 80, 90, 110, 170, 95, 120, 85, 90, 90, 75);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        // row 1: filters, row 2: actions for the selected payment (so buttons never overlap)
        top.add(UI.toolbar(UI.field("Search", search), UI.field("Class", fClass), UI.field("Status", fStatus)), BorderLayout.NORTH);
        JLabel hint = UI.subtitle("Select a payment, then:");
        JPanel actions = UI.toolbar(hint, view, reschedule, cancel);
        actions.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        top.add(actions, BorderLayout.SOUTH);

        JPanel north = new JPanel(new BorderLayout(0, 16));
        north.setOpaque(false);
        north.add(cards, BorderLayout.NORTH);
        north.add(top, BorderLayout.SOUTH);

        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setOpaque(false);
        body.add(north, BorderLayout.NORTH);
        body.add(UI.scroll(table), BorderLayout.CENTER);
        body.add(UI.subtitle("To pay, book a class in Book Classes. Bookings are non-refundable; refunds are only given if the instructor cancels."),
                BorderLayout.SOUTH);

        root = UI.page("Manage Payment", "Search and view your payments and receipts, and reschedule or cancel paid bookings.", body);
    }

    @Override public JComponent getComponent() { return root; }

    private List<Payment> myPayments() {
        return DataStore.payments.stream().filter(p -> p.getStudentId().equals(studentId)).collect(Collectors.toList());
    }

    @Override
    public void refresh() {
        List<Payment> all = myPayments();
        // net total: paid amounts minus refunds
        cTotal.setText(Format.rm(all.stream().mapToDouble(Payment::getAmount).sum()));
        cSessions.setText(String.valueOf(all.stream().filter(p -> Payment.PAID.equals(p.getStatus())).count()));
        cRefunded.setText(Format.rm(-all.stream().filter(Payment::isRefundRecord).mapToDouble(Payment::getAmount).sum()));
        cCount.setText(String.valueOf(all.stream().filter(p -> !p.isRefundRecord()).map(Payment::getReference).distinct().count()));

        String q = search.getText().trim().toLowerCase();
        Object cl = fClass.getSelectedItem();
        String st = (String) fStatus.getSelectedItem();
        model.setRowCount(0);
        shown.clear();
        all.stream().sorted(Comparator.comparing(Payment::getDate).thenComparing(Payment::getId).reversed()).forEach(p -> {
            String cls = DataStore.className(p.getClassId());
            LocalDate session = Billing.sessionDateOf(p);
            if (cl instanceof ClassInfo && !((ClassInfo) cl).getId().equals(p.getClassId())) return;
            if (st != null && !st.startsWith("All") && !p.getStatus().equals(st)) return;
            String text = (p.getId() + " " + p.getReference() + " " + cls + " " + p.getMethod() + " "
                    + Format.date(session) + " " + p.getStatus()).toLowerCase();
            if (!q.isEmpty() && !text.contains(q)) return;
            shown.add(p);
            model.addRow(new Object[] { p.getId(), Format.date(p.getDate()), p.getReference(), cls,
                    session == null ? Format.month(p.getMonth()) : Format.date(session),
                    p.getMethod(), Format.rm(p.getAmount()), p.getStatus(), bookingStatus(p),
                    p.isRefundRecord() ? "-" : p.hasReceipt() ? "Uploaded" : "None" });
        });
    }

    /* ---------------- View (receipt for one transaction) ---------------- */

    private Booking bookingOf(Payment p) {
        return DataStore.bookings.stream().filter(b -> b.getId().equals(p.getBookingId())).findFirst().orElse(null);
    }

    private String bookingStatus(Payment p) {
        if (p.isRefundRecord()) return "";
        Booking b = bookingOf(p);
        return b == null ? "-" : b.getDisplayStatus();
    }

    /** The booking of the selected payment row (shows an error and returns null if there isn't one). */
    private Booking selectedBooking() {
        int i = table.getSelectedRow();
        if (i < 0) { UI.error(root, "Please select a payment first."); return null; }
        Payment p = shown.get(i);
        if (p.isRefundRecord()) { UI.error(root, "This row is a refund record. Please select the payment of a booking."); return null; }
        Booking b = bookingOf(p);
        if (b == null) UI.error(root, "This payment is not linked to a booking.");
        return b;
    }

    /** Receipt for one transaction (all payments that share a reference number). */
    static void showReceipt(Component parent, String reference) {
        List<Payment> items = DataStore.payments.stream().filter(p -> p.getReference().equals(reference))
                .sorted(Comparator.comparing(Payment::getId)).collect(Collectors.toList());
        if (items.isEmpty()) return;
        Payment first = items.get(0);
        boolean refund = first.isRefundRecord();
        double sum = items.stream().mapToDouble(Payment::getAmount).sum();

        JLabel head = UI.subtitle(academy.common.Brand.NAME + " - " + (refund ? "Refund Note" : "Official Receipt"));
        JLabel amt = new JLabel(Format.rm(sum));
        amt.setFont(Theme.bold(26));
        amt.setForeground(Theme.DARKER_BLUE);
        amt.setBorder(new EmptyBorder(4, 0, 10, 0));

        DefaultTableModel lm = UI.model("Payment ID", "Class", "Session Date", "Amount", "Status");
        for (Payment p : items) {
            lm.addRow(new Object[] { p.getId(), DataStore.className(p.getClassId()), Format.date(Billing.sessionDateOf(p)),
                    Format.rm(p.getAmount()), p.getStatus() });
        }
        JTable lt = UI.table(lm);
        lt.getColumnModel().getColumn(4).setCellRenderer(new UI.BadgeRenderer());
        JScrollPane lsp = UI.scroll(lt);
        lsp.setPreferredSize(new Dimension(520, Math.min(40 + items.size() * 35, 200)));

        JPanel receipt = new JPanel(new BorderLayout(0, 10));
        receipt.setBackground(Theme.WHITE);
        receipt.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createDashedBorder(Theme.BLUE_GRAY, 4, 3), new EmptyBorder(14, 16, 14, 16)));
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(head, BorderLayout.NORTH);
        top.add(amt, BorderLayout.CENTER);
        top.add(UI.details("Reference", reference,
                "Student", DataStore.student(first.getStudentId()).getName() + " (" + first.getStudentId() + ")",
                "Method", first.getMethod(), "Date", Format.date(first.getDate())), BorderLayout.SOUTH);
        receipt.add(top, BorderLayout.NORTH);
        receipt.add(lsp, BorderLayout.CENTER);

        /* receipt picture uploaded by the student */
        if (!refund) {
            JPanel picRow = new JPanel(new BorderLayout(12, 0));
            picRow.setOpaque(false);
            java.awt.image.BufferedImage img = ReceiptImages.load(first.getReceiptFile());
            if (img != null) {
                JLabel thumb = new JLabel(ReceiptImages.thumbnail(img, 120, 90));
                thumb.setBorder(BorderFactory.createLineBorder(Theme.LIGHT_BLUE));
                JButton full = UI.button("View Full Picture", UI.Kind.OUTLINE);
                full.addActionListener(e -> ReceiptImages.showFull(full, first.getReceiptFile(), "Receipt Picture - " + reference));
                picRow.add(thumb, BorderLayout.WEST);
                picRow.add(UI.toolbar(full), BorderLayout.CENTER);
            } else {
                picRow.add(UI.subtitle(first.hasReceipt() ? "Receipt picture file not found."
                        : "No receipt picture (paid before receipt upload was added)."), BorderLayout.CENTER);
            }
            receipt.add(UI.field("Uploaded Receipt Picture", picRow), BorderLayout.SOUTH);
        }

        JPanel body = new JPanel(new BorderLayout());
        body.add(receipt);
        JButton close = UI.button("Close", UI.Kind.SECONDARY);
        JDialog d = UI.dialog(parent, refund ? "Refund Details" : "Payment Receipt", body, close);
        close.addActionListener(e -> d.dispose());
        d.setVisible(true);
    }
}
