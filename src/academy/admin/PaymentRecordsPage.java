package academy.admin;

import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

import academy.common.Page;
import academy.common.UI;
import academy.data.DataStore;
import academy.data.Format;
import academy.model.Payment;
import academy.model.Student;
import academy.student.ReceiptImages;

/**
 * Read-only payment history with search, student and status filters, totals and receipt viewing.
 * Payments of deleted students are kept and shown with "(deleted)" after the name.
 */
public class PaymentRecordsPage implements Page {
    private static final String[] STATUSES = {
            "All Statuses", Payment.PAID, Payment.REFUNDED, Payment.REFUND, Payment.NO_REFUND
    };

    private final JTextField search = UI.textField(16);
    private final JComboBox<StudentOption> studentFilter = UI.combo();
    private final JComboBox<String> statusFilter = UI.combo();
    private final DefaultTableModel model = UI.model(
            "Payment ID", "Student ID", "Student", "Class", "Date", "Method", "Amount", "Status");
    private final JTable table = UI.table(model);
    private final List<Payment> shown = new ArrayList<>();
    private final JLabel summary = UI.subtitle("");
    private final JPanel root;
    private boolean fillingStudents;

    public PaymentRecordsPage() {
        for (String s : STATUSES) statusFilter.addItem(s);
        UI.onChange(search, this::refresh);
        UI.onSelect(studentFilter, () -> { if (!fillingStudents) refresh(); });
        UI.onSelect(statusFilter, this::refresh);
        table.getColumnModel().getColumn(7).setCellRenderer(new UI.BadgeRenderer());
        UI.setColumnWidths(table, 110, 95, 220, 190, 110, 140, 95, 95);

        JButton view = UI.button("View", UI.Kind.SECONDARY);
        JButton receipt = UI.button("View Receipt", UI.Kind.SECONDARY);
        view.addActionListener(e -> viewSelected());
        receipt.addActionListener(e -> viewReceipt());
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(UI.toolbar(UI.field("Search", search), UI.field("Student", studentFilter),
                UI.field("Status", statusFilter)), BorderLayout.WEST);
        top.add(UI.toolbar(UI.field(" ", view), UI.field(" ", receipt)), BorderLayout.EAST);
        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setOpaque(false);
        content.add(top, BorderLayout.NORTH);
        content.add(UI.scroll(table), BorderLayout.CENTER);
        content.add(summary, BorderLayout.SOUTH);
        root = UI.page("Payment Records",
                "Search payment records by student or status, and view the receipts students uploaded.", content);
    }

    @Override public JComponent getComponent() { return root; }

    @Override
    public void refresh() {
        fillStudents();
        String query = search.getText().trim().toLowerCase(Locale.ROOT);
        StudentOption selected = (StudentOption) studentFilter.getSelectedItem();
        String status = statusFilter.getSelectedIndex() <= 0 ? "" : statusFilter.getSelectedItem().toString();
        model.setRowCount(0);
        shown.clear();
        double total = 0;
        double refunds = 0;
        List<Payment> sorted = new ArrayList<>(DataStore.payments);
        sorted.sort(Comparator.comparing(Payment::getDate, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(Payment::getId).reversed());
        for (Payment payment : sorted) {
            if (selected != null && !selected.id.isEmpty() && !selected.id.equals(payment.getStudentId())) continue;
            if (!status.isEmpty() && !status.equals(payment.getStatus())) continue;
            String studentName = DeletedStudents.nameOf(payment.getStudentId());
            String className = DataStore.className(payment.getClassId());
            String searchable = (payment.getId() + " " + payment.getReference() + " " + payment.getStudentId() + " "
                    + studentName + " " + className + " " + payment.getMethod() + " " + payment.getStatus() + " "
                    + Format.month(payment.getMonth()) + " " + Format.date(payment.getDate())).toLowerCase(Locale.ROOT);
            if (!query.isEmpty() && !searchable.contains(query)) continue;
            shown.add(payment);
            total += payment.getAmount();
            if (payment.getAmount() < 0) refunds += -payment.getAmount();
            model.addRow(new Object[] { payment.getId(), payment.getStudentId(), studentName, className,
                    Format.date(payment.getDate()), payment.getMethod(),
                    Format.rm(payment.getAmount()), payment.getStatus() });
        }
        summary.setText("Showing " + shown.size() + " payment(s)   |   Refunded: " + Format.rm(refunds)
                + "   |   Net total: " + Format.rm(total));
    }

    /** Rebuilt every time, so new students (and deleted students who still have payments) appear. */
    private void fillStudents() {
        StudentOption before = (StudentOption) studentFilter.getSelectedItem();
        String keepId = before == null ? "" : before.id;
        Map<String, String> options = new LinkedHashMap<>();
        for (Student student : DataStore.students) options.put(student.getId(), student.getName());
        DataStore.payments.stream().map(Payment::getStudentId).distinct().sorted()
                .filter(id -> !options.containsKey(id))
                .forEach(id -> options.put(id, DeletedStudents.nameOf(id)));

        fillingStudents = true;
        studentFilter.removeAllItems();
        studentFilter.addItem(new StudentOption("", "All Students"));
        StudentOption toSelect = null;
        for (Map.Entry<String, String> e : options.entrySet()) {
            StudentOption option = new StudentOption(e.getKey(), e.getValue() + " (" + e.getKey() + ")");
            studentFilter.addItem(option);
            if (option.id.equals(keepId)) toSelect = option;
        }
        studentFilter.setSelectedIndex(0);
        if (toSelect != null) studentFilter.setSelectedItem(toSelect);
        fillingStudents = false;
    }

    private Payment selectedPayment() {
        int selected = table.getSelectedRow();
        if (selected < 0) {
            UI.error(root, "Please select a payment record first.");
            return null;
        }
        return shown.get(table.convertRowIndexToModel(selected));
    }

    private void viewSelected() {
        Payment payment = selectedPayment();
        if (payment == null) return;
        String receipt = payment.getReceiptFile();
        JOptionPane.showMessageDialog(root, UI.details(
                "Payment ID", payment.getId(),
                "Student", DeletedStudents.nameOf(payment.getStudentId()) + " (" + payment.getStudentId() + ")",
                "Class", DataStore.className(payment.getClassId()) + " (" + payment.getClassId() + ")",
                "For month", Format.month(payment.getMonth()),
                "Date paid", Format.date(payment.getDate()),
                "Method", payment.getMethod(),
                "Amount", Format.rm(payment.getAmount()),
                "Status", Format.orDash(payment.getStatus()),
                "Booking", Format.orDash(payment.getBookingId()),
                "Reference", Format.orDash(payment.getReference()),
                "Receipt", receipt == null || receipt.isEmpty() ? "Not uploaded" : "Uploaded (click View Receipt)"),
                "Payment Details", JOptionPane.INFORMATION_MESSAGE);
    }

    private void viewReceipt() {
        Payment payment = selectedPayment();
        if (payment == null) return;
        String receipt = payment.getReceiptFile();
        if (receipt == null || receipt.isEmpty()) {
            UI.error(root, "No receipt was uploaded for payment " + payment.getId() + ".");
            return;
        }
        ReceiptImages.showFull(root, receipt, "Receipt - " + payment.getId());
    }

    private static final class StudentOption {
        private final String id;
        private final String label;

        private StudentOption(String id, String label) {
            this.id = id;
            this.label = label;
        }

        @Override public String toString() { return label; }
    }
}
