package academy.admin;

import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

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

/** Read-only payment history with search, student filter and filtered total. */
public class PaymentRecordsPage implements Page {
    private final JTextField search = UI.textField(18);
    private final JComboBox<StudentOption> studentFilter = UI.combo();
    private final DefaultTableModel model = UI.model(
            "Payment ID", "Student ID", "Student", "Class", "For Month", "Date", "Method", "Amount");
    private final JTable table = UI.table(model);
    private final List<Payment> shown = new ArrayList<>();
    private final JLabel summary = UI.subtitle("");
    private final JPanel root;

    public PaymentRecordsPage() {
        studentFilter.addItem(new StudentOption("", "All Students"));
        for (Student student : DataStore.students) {
            studentFilter.addItem(new StudentOption(student.getId(), student.getName() + " (" + student.getId() + ")"));
        }
        UI.onChange(search, this::refresh);
        UI.onSelect(studentFilter, this::refresh);

        JButton view = UI.button("View", UI.Kind.SECONDARY);
        view.addActionListener(e -> viewSelected());
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(UI.toolbar(UI.field("Search", search), UI.field("Student", studentFilter),
                UI.field(" ", view)), BorderLayout.WEST);
        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setOpaque(false);
        content.add(top, BorderLayout.NORTH);
        content.add(UI.scroll(table), BorderLayout.CENTER);
        content.add(summary, BorderLayout.SOUTH);
        root = UI.page("Payment Records", "Search and review payment records, optionally filtered by student.", content);
    }

    @Override public JComponent getComponent() { return root; }

    @Override
    public void refresh() {
        String query = search.getText().trim().toLowerCase(Locale.ROOT);
        StudentOption selected = (StudentOption) studentFilter.getSelectedItem();
        model.setRowCount(0);
        shown.clear();
        double total = 0;
        for (Payment payment : DataStore.payments) {
            if (selected != null && !selected.id.isEmpty() && !selected.id.equals(payment.getStudentId())) continue;
            Student student = DataStore.student(payment.getStudentId());
            String className = DataStore.className(payment.getClassId());
            String searchable = (payment.getId() + " " + payment.getReference() + " " + payment.getStudentId() + " "
                    + student.getName() + " " + className + " " + payment.getMethod() + " "
                    + Format.month(payment.getMonth()) + " " + Format.date(payment.getDate())).toLowerCase(Locale.ROOT);
            if (!query.isEmpty() && !searchable.contains(query)) continue;
            shown.add(payment);
            total += payment.getAmount();
            model.addRow(new Object[] { payment.getId(), payment.getStudentId(), student.getName(), className,
                    Format.month(payment.getMonth()), Format.date(payment.getDate()), payment.getMethod(),
                    Format.rm(payment.getAmount()) });
        }
        summary.setText("Showing " + shown.size() + " payment(s)  |  Filtered total: " + Format.rm(total));
    }

    private void viewSelected() {
        int selected = table.getSelectedRow();
        if (selected < 0) {
            UI.error(root, "Please select a payment record first.");
            return;
        }
        Payment payment = shown.get(selected);
        Student student = DataStore.student(payment.getStudentId());
        JOptionPane.showMessageDialog(root, UI.details(
                "Payment ID", payment.getId(),
                "Student", student.getName() + " (" + payment.getStudentId() + ")",
                "Class", DataStore.className(payment.getClassId()) + " (" + payment.getClassId() + ")",
                "For month", Format.month(payment.getMonth()),
                "Date paid", Format.date(payment.getDate()),
                "Method", payment.getMethod(),
                "Amount", Format.rm(payment.getAmount()),
                "Reference", Format.orDash(payment.getReference())), "Payment Details", JOptionPane.INFORMATION_MESSAGE);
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
