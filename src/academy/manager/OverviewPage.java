package academy.manager;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.Comparator;
import java.util.List;

import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.table.DefaultTableModel;

import academy.common.Page;
import academy.common.Theme;
import academy.common.UI;
import academy.data.DataStore;
import academy.data.Format;
import academy.model.Administrator;
import academy.model.Booking;
import academy.model.Payment;

/** Manager dashboard with administrator, staff, registration and revenue totals. */
public final class OverviewPage implements Page {
    private JPanel root;
    private final javax.swing.JLabel totalAdministrators;
    private final javax.swing.JLabel totalStaff;
    private final javax.swing.JLabel totalRegistrations;
    private final javax.swing.JLabel totalRevenue;
    private final DefaultTableModel model = UI.model("Administrator ID", "Name", "Username");

    public OverviewPage() {
        JPanel cards = UI.cardRow(4);
        totalAdministrators = UI.statCard(cards, "Total Administrators", Theme.MAIN_BLUE);
        totalStaff = UI.statCard(cards, "Total Staff", Theme.DARKER_MAIN_BLUE);
        totalRegistrations = UI.statCard(cards, "Class Registrations", Theme.PRESENT);
        totalRevenue = UI.statCard(cards, "Total Revenue", Theme.LATE);

        javax.swing.JTable table = UI.table(model);
        JScrollPane tableScroll = UI.scroll(table);
        tableScroll.setPreferredSize(new Dimension(800, 260));
        JPanel tableBody = new JPanel(new BorderLayout());
        tableBody.setOpaque(false);
        tableBody.add(tableScroll, BorderLayout.CENTER);

        JPanel content = UI.stack(cards, UI.section("Administrator List", tableBody));
        JScrollPane pageScroll = new JScrollPane(content);
        pageScroll.setBorder(null);
        pageScroll.getViewport().setBackground(Theme.WHITE);
        pageScroll.getVerticalScrollBar().setUnitIncrement(16);
        root = UI.page("Manager Overview", "Academy administration at a glance.", pageScroll);
    }

    @Override public JComponent getComponent() { return root; }

    @Override
    public void refresh() {
        List<Administrator> all = new java.util.ArrayList<>(DataStore.administrators);
        totalAdministrators.setText(String.valueOf(all.size()));
        totalStaff.setText(String.valueOf(all.size() + DataStore.instructors.size() + DataStore.staff.size()));
        int registrations = 0;
        double revenue = 0;
        for (DataStore.RevenueRecord record : DataStore.monthlyRevenue) {
            registrations += record.getRegistrations();
            revenue += record.getRevenue();
        }
        for (Booking booking : DataStore.bookings) {
            if (!"Booked".equalsIgnoreCase(booking.getStatus())
                    || hasReportMonth(java.time.YearMonth.from(booking.getSessionDate()))) continue;
            registrations++;
        }
        for (Payment payment : DataStore.payments) {
            if (!hasReportMonth(payment.getMonth())) revenue += payment.getAmount();
        }
        totalRegistrations.setText(String.valueOf(registrations));
        totalRevenue.setText(Format.rm(revenue));

        all.sort(Comparator.comparing(Administrator::getName, String.CASE_INSENSITIVE_ORDER));
        model.setRowCount(0);
        for (Administrator administrator : all) {
            model.addRow(new Object[] { administrator.getId(), administrator.getName(), administrator.getUsername() });
        }
    }

    private boolean hasReportMonth(java.time.YearMonth month) {
        for (DataStore.RevenueRecord record : DataStore.monthlyRevenue) {
            if (record.getMonth().equals(month)) return true;
        }
        return false;
    }
}
