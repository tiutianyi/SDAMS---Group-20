package academy.student;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.YearMonth;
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
import academy.model.ClassInfo;
import academy.model.Payment;

/** Manage Payment: Add, Search, View. */
public class PaymentPage implements Page {

    private final String studentId;
    private JPanel root;
    private final JLabel cTotal, cCount, cLast;
    private final JTextField search = UI.textField(20);
    private final JComboBox<Object> fClass = UI.combo();
    private final JComboBox<String> fMethod = UI.combo();
    private final DefaultTableModel model = UI.model("Payment ID", "Date", "Reference", "Class", "For Month", "Method", "Amount", "Status");
    private final JTable table = UI.table(model);
    private final List<Payment> shown = new ArrayList<>();

    public PaymentPage(String studentId) {
        this.studentId = studentId;

        JPanel cards = UI.cardRow(3);
        cTotal = UI.statCard(cards, "Total Paid", Theme.MAIN_BLUE);
        cCount = UI.statCard(cards, "Payments Made", Theme.PRESENT);
        cLast = UI.statCard(cards, "Last Payment", Theme.LATE);

        fClass.addItem("All Classes");
        for (ClassInfo c : DataStore.classes) fClass.addItem(c);
        fMethod.addItem("All Methods");
        for (String m : Payment.METHODS) fMethod.addItem(m);
        UI.onChange(search, this::refresh);
        UI.onSelect(fClass, this::refresh);
        UI.onSelect(fMethod, this::refresh);

        JButton add = UI.button("+ Add Payment");
        JButton view = UI.button("View Receipt", UI.Kind.SECONDARY);
        add.addActionListener(e -> openAdd());
        view.addActionListener(e -> {
            int i = table.getSelectedRow();
            if (i < 0) { UI.error(root, "Please select a payment first."); return; }
            showReceipt(shown.get(i));
        });
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.getSelectedRow() >= 0) showReceipt(shown.get(table.getSelectedRow()));
            }
        });
        table.getColumnModel().getColumn(7).setCellRenderer(new UI.BadgeRenderer());

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(UI.toolbar(UI.field("Search", search), UI.field("Class", fClass), UI.field("Method", fMethod),
                UI.field(" ", view)), BorderLayout.WEST);
        top.add(UI.toolbar(UI.field(" ", add)), BorderLayout.EAST);

        JPanel north = new JPanel(new BorderLayout(0, 16));
        north.setOpaque(false);
        north.add(cards, BorderLayout.NORTH);
        north.add(top, BorderLayout.SOUTH);

        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setOpaque(false);
        body.add(north, BorderLayout.NORTH);
        body.add(UI.scroll(table), BorderLayout.CENTER);

        root = UI.page("Manage Payment", "Add, search and view your monthly class fee payments.", body);
    }

    @Override public JComponent getComponent() { return root; }

    private List<Payment> myPayments() {
        return DataStore.payments.stream().filter(p -> p.getStudentId().equals(studentId)).collect(Collectors.toList());
    }

    @Override
    public void refresh() {
        List<Payment> all = myPayments();
        cTotal.setText(Format.rm(all.stream().mapToDouble(Payment::getAmount).sum()));
        cCount.setText(String.valueOf(all.size()));
        cLast.setText(all.stream().map(Payment::getDate).max(Comparator.naturalOrder()).map(Format::date).orElse("-"));
        cLast.setFont(Theme.bold(18));

        String q = search.getText().trim().toLowerCase();
        Object cl = fClass.getSelectedItem();
        String me = (String) fMethod.getSelectedItem();
        model.setRowCount(0);
        shown.clear();
        all.stream().sorted(Comparator.comparing(Payment::getDate).thenComparing(Payment::getId).reversed()).forEach(p -> {
            String cls = DataStore.className(p.getClassId());
            if (cl instanceof ClassInfo && !((ClassInfo) cl).getId().equals(p.getClassId())) return;
            if (me != null && !me.startsWith("All") && !p.getMethod().equals(me)) return;
            String text = (p.getId() + " " + p.getReference() + " " + cls + " " + p.getMethod() + " " + Format.month(p.getMonth())).toLowerCase();
            if (!q.isEmpty() && !text.contains(q)) return;
            shown.add(p);
            model.addRow(new Object[] { p.getId(), Format.date(p.getDate()), p.getReference(), cls, Format.month(p.getMonth()),
                    p.getMethod(), Format.rm(p.getAmount()), "Paid" });
        });
    }

    /* ---------------- Add ---------------- */

    private void openAdd() {
        JComboBox<ClassInfo> cls = UI.combo();
        cls.setPreferredSize(new Dimension(300, 34));
        for (ClassInfo c : DataStore.classes) cls.addItem(c);

        JComboBox<YearMonth> month = UI.combo();
        YearMonth now = YearMonth.now();
        for (int i = -2; i <= 2; i++) month.addItem(now.plusMonths(i));
        month.setSelectedItem(now);
        month.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                return super.getListCellRendererComponent(l, v instanceof YearMonth ? Format.month((YearMonth) v) : v, i, s, f);
            }
        });

        JComboBox<String> method = UI.combo();
        for (String m : Payment.METHODS) method.addItem(m);
        method.setPreferredSize(new Dimension(300, 34));

        JLabel amount = new JLabel();
        amount.setFont(Theme.bold(24));
        amount.setForeground(Theme.DARKER_BLUE);
        JLabel note = UI.subtitle(" ");

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0; g.fill = GridBagConstraints.HORIZONTAL; g.insets = new Insets(5, 0, 5, 0);
        form.add(UI.field("Class", cls), g);
        form.add(UI.field("For Month", month), g);
        form.add(UI.field("Payment Method", method), g);
        form.add(UI.field("Amount (monthly fee)", amount), g);
        form.add(note, g);

        JButton cancel = UI.button("Cancel", UI.Kind.SECONDARY);
        JButton pay = UI.button("Make Payment");

        Runnable update = () -> {
            ClassInfo c = (ClassInfo) cls.getSelectedItem();
            YearMonth m = (YearMonth) month.getSelectedItem();
            amount.setText(Format.rm(c.getMonthlyFee()));
            boolean dup = myPayments().stream().anyMatch(p -> p.getClassId().equals(c.getId()) && p.getMonth().equals(m));
            note.setText(dup ? "You have already paid this class for " + Format.month(m) + "."
                             : "The amount is the monthly fee for the selected class.");
            note.setForeground(dup ? Theme.ABSENT : Theme.GRAY);
            pay.setEnabled(!dup);
        };
        cls.addActionListener(e -> update.run());
        month.addActionListener(e -> update.run());
        update.run();

        JDialog d = UI.dialog(root, "Add Payment", form, cancel, pay);
        cancel.addActionListener(e -> d.dispose());
        pay.addActionListener(e -> {
            ClassInfo c = (ClassInfo) cls.getSelectedItem();
            YearMonth m = (YearMonth) month.getSelectedItem();
            if (!UI.confirm(d, "Pay " + Format.rm(c.getMonthlyFee()) + " for " + c.getName() + " (" + Format.month(m)
                    + ") by " + method.getSelectedItem() + "?")) return;
            String id = DataStore.nextPaymentId();
            Payment p = new Payment(id, studentId, c.getId(), m, c.getMonthlyFee(), (String) method.getSelectedItem(),
                    LocalDate.now(), DataStore.paymentReference(m, id));
            DataStore.payments.add(p);
            DataStore.savePayments();
            d.dispose();
            refresh();
            showReceipt(p);
        });
        d.setVisible(true);
    }

    /* ---------------- View ---------------- */

    private void showReceipt(Payment p) {
        JLabel head = UI.subtitle("Self Defence Academy - Official Receipt");
        JLabel amt = new JLabel(Format.rm(p.getAmount()));
        amt.setFont(Theme.bold(26));
        amt.setForeground(Theme.DARKER_BLUE);
        amt.setBorder(new EmptyBorder(4, 0, 10, 0));

        JPanel receipt = new JPanel(new BorderLayout());
        receipt.setBackground(Theme.WHITE);
        receipt.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createDashedBorder(Theme.BLUE_GRAY, 4, 3), new EmptyBorder(14, 16, 14, 16)));
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(head, BorderLayout.NORTH);
        top.add(amt, BorderLayout.CENTER);
        receipt.add(top, BorderLayout.NORTH);
        receipt.add(UI.details("Payment ID", p.getId(), "Reference", p.getReference(),
                "Student", DataStore.student(p.getStudentId()).getName() + " (" + p.getStudentId() + ")",
                "Class", DataStore.className(p.getClassId()), "For Month", Format.month(p.getMonth()),
                "Method", p.getMethod(), "Date Paid", Format.date(p.getDate()), "Status", "Paid"), BorderLayout.CENTER);

        JPanel body = new JPanel(new BorderLayout());
        body.add(receipt);
        JButton close = UI.button("Close", UI.Kind.SECONDARY);
        JDialog d = UI.dialog(root, "Payment Receipt", body, close);
        close.addActionListener(e -> d.dispose());
        d.setVisible(true);
    }
}
