package academy.manager;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import javax.swing.JComponent;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

import academy.common.Page;
import academy.common.Theme;
import academy.common.UI;
import academy.data.DataStore;
import academy.data.Format;
import academy.model.Booking;
import academy.model.Payment;

/** Monthly and yearly revenue trends, registrations and searchable period summaries. */
public final class RevenueReportPage implements Page {
    private static final String MONTHLY = "Monthly";
    private static final String YEARLY = "Yearly";
    private static final DateTimeFormatter MONTH_LABEL = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH);

    private JPanel root;
    private final JComboBox<String> period = UI.combo();
    private final JComboBox<Integer> year = UI.combo();
    private final JTextField search = UI.textField(18);
    private final JLabel totalRevenue;
    private final JLabel totalRegistrations;
    private final JLabel bottomRevenue = new JLabel("RM 0.00");
    private final JLabel bottomRegistrations = new JLabel("0");
    private final JLabel averageRevenue = new JLabel("RM 0.00");
    private final DefaultTableModel model = UI.model("Period", "Class Registrations", "Total Revenue");
    private final javax.swing.JTable table = UI.table(model);
    private final RevenueChart chart = new RevenueChart();
    private boolean updatingFilters;
    private List<DataStore.RevenueRecord> revenueRecords = new ArrayList<>();

    public RevenueReportPage() {
        period.addItem(MONTHLY);
        period.addItem(YEARLY);
        period.setPreferredSize(new Dimension(150, 34));
        year.setPreferredSize(new Dimension(110, 34));
        UI.onSelect(period, () -> {
            year.setEnabled(MONTHLY.equals(period.getSelectedItem()));
            applyFilters();
        });
        UI.onSelect(year, this::applyFilters);
        UI.onChange(search, this::applyFilters);

        JPanel cards = UI.cardRow(2);
        totalRevenue = UI.statCard(cards, "Total Revenue", Theme.MAIN_BLUE);
        totalRegistrations = UI.statCard(cards, "Class Registrations", Theme.PRESENT);

        JPanel filters = UI.toolbar(UI.field("Report Period", period), UI.field("Year", year));
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(UI.subtitle("Review class-fee revenue and registrations over time."), BorderLayout.WEST);
        header.add(filters, BorderLayout.EAST);

        chart.setPreferredSize(new Dimension(800, 280));
        JPanel chartBody = new JPanel(new BorderLayout());
        chartBody.setBackground(Theme.WHITE);
        chartBody.add(chart, BorderLayout.CENTER);

        JPanel summaryHeader = new JPanel(new BorderLayout());
        summaryHeader.setOpaque(false);
        summaryHeader.add(UI.label("Revenue Summary"), BorderLayout.WEST);
        summaryHeader.add(UI.field("Search period", search), BorderLayout.EAST);
        JPanel summaryBody = new JPanel(new BorderLayout(0, 10));
        summaryBody.setOpaque(false);
        summaryBody.add(summaryHeader, BorderLayout.NORTH);
        summaryBody.add(UI.scroll(table), BorderLayout.CENTER);

        JPanel bottomSummary = new JPanel(new java.awt.GridLayout(1, 3, 12, 0));
        bottomSummary.setOpaque(false);
        bottomSummary.add(summaryItem("Revenue in filtered periods", bottomRevenue));
        bottomSummary.add(summaryItem("Registrations in filtered periods", bottomRegistrations));
        bottomSummary.add(summaryItem("Average revenue per registration", averageRevenue));

        JPanel content = new JPanel();
        content.setLayout(new javax.swing.BoxLayout(content, javax.swing.BoxLayout.Y_AXIS));
        content.setOpaque(false);
        addSection(content, header);
        addSection(content, cards);
        addSection(content, UI.section("Revenue Trend", chartBody));
        addSection(content, UI.section("Revenue Summary", summaryBody));
        addSection(content, UI.section("Period Totals", bottomSummary));
        JScrollPane pageScroll = new JScrollPane(content);
        pageScroll.setBorder(null);
        pageScroll.getViewport().setBackground(Theme.WHITE);
        pageScroll.getVerticalScrollBar().setUnitIncrement(16);
        root = UI.page("Revenue Report",
                "View and search monthly or yearly class registration and revenue totals.", pageScroll);
    }

    private void addSection(JPanel content, JComponent component) {
        component.setAlignmentX(JComponent.LEFT_ALIGNMENT);
        component.setMaximumSize(new Dimension(Integer.MAX_VALUE, component.getPreferredSize().height));
        content.add(component);
        content.add(javax.swing.Box.createVerticalStrut(14));
    }

    private JPanel summaryItem(String title, JLabel value) {
        JPanel item = new JPanel(new BorderLayout(0, 6));
        item.setBackground(Theme.WHITE);
        item.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createLineBorder(Theme.LIGHT_BLUE),
                javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        JLabel label = UI.label(title);
        value.setFont(Theme.bold(17));
        value.setForeground(Theme.DARKER_BLUE);
        item.add(label, BorderLayout.NORTH);
        item.add(value, BorderLayout.CENTER);
        return item;
    }

    @Override public JComponent getComponent() { return root; }

    @Override
    public void refresh() {
        revenueRecords = new ArrayList<>(DataStore.monthlyRevenue);
        Integer selectedYear = (Integer) year.getSelectedItem();
        Set<Integer> years = new LinkedHashSet<>();
        years.add(LocalDate.now().getYear());
        for (Payment payment : DataStore.payments) years.add(payment.getMonth().getYear());
        for (Booking booking : DataStore.bookings) years.add(booking.getSessionDate().getYear());
        for (DataStore.RevenueRecord record : revenueRecords) years.add(record.getMonth().getYear());
        List<Integer> sortedYears = new ArrayList<>(years);
        sortedYears.sort(Comparator.reverseOrder());
        updatingFilters = true;
        year.removeAllItems();
        for (Integer item : sortedYears) year.addItem(item);
        if (selectedYear != null && years.contains(selectedYear)) year.setSelectedItem(selectedYear);
        else year.setSelectedItem(LocalDate.now().getYear());
        year.setEnabled(MONTHLY.equals(period.getSelectedItem()));
        updatingFilters = false;
        applyFilters();
    }

    private void applyFilters() {
        if (updatingFilters) return;
        List<PeriodSummary> all = createSummaries();
        String query = search.getText().trim().toLowerCase(Locale.ROOT);
        List<PeriodSummary> filtered = new ArrayList<>();
        for (PeriodSummary summary : all) {
            if (query.isEmpty() || summary.label.toLowerCase(Locale.ROOT).contains(query)) filtered.add(summary);
        }

        model.setRowCount(0);
        double revenue = 0;
        int registrations = 0;
        List<String> labels = new ArrayList<>();
        List<Double> values = new ArrayList<>();
        for (PeriodSummary summary : filtered) {
            model.addRow(new Object[] { summary.label, summary.registrations, Format.rm(summary.revenue) });
            revenue += summary.revenue;
            registrations += summary.registrations;
            labels.add(summary.chartLabel);
            values.add(summary.revenue);
        }
        totalRevenue.setText(Format.rm(revenue));
        totalRegistrations.setText(String.valueOf(registrations));
        bottomRevenue.setText(Format.rm(revenue));
        bottomRegistrations.setText(String.valueOf(registrations));
        averageRevenue.setText(Format.rm(registrations == 0 ? 0 : revenue / registrations));
        chart.setData(labels, values);
    }

    private List<PeriodSummary> createSummaries() {
        List<PeriodSummary> summaries = new ArrayList<>();
        String selectedPeriod = (String) period.getSelectedItem();
        if (MONTHLY.equals(selectedPeriod)) {
            Integer selectedYear = (Integer) year.getSelectedItem();
            if (selectedYear == null) return summaries;
            for (int month = 1; month <= 12; month++) {
                YearMonth value = YearMonth.of(selectedYear, month);
                summaries.add(summary(value, value.format(MONTH_LABEL), value.format(DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH))));
            }
        } else {
            Set<Integer> years = new LinkedHashSet<>();
            for (Payment payment : DataStore.payments) years.add(payment.getMonth().getYear());
            for (Booking booking : DataStore.bookings) years.add(booking.getSessionDate().getYear());
            for (DataStore.RevenueRecord record : revenueRecords) years.add(record.getMonth().getYear());
            if (years.isEmpty()) years.add(LocalDate.now().getYear());
            List<Integer> sorted = new ArrayList<>(years);
            sorted.sort(Comparator.naturalOrder());
            for (Integer yearValue : sorted) {
                PeriodSummary summary = summary(yearValue, String.valueOf(yearValue), String.valueOf(yearValue));
                summaries.add(summary);
            }
        }
        return summaries;
    }

    private PeriodSummary summary(YearMonth month, String label, String chartLabel) {
        for (DataStore.RevenueRecord record : revenueRecords) {
            if (record.getMonth().equals(month)) {
                return new PeriodSummary(label, chartLabel, record.getRevenue(), record.getRegistrations());
            }
        }
        double revenue = DataStore.payments.stream()
                .filter(payment -> payment.getMonth().equals(month))
                .mapToDouble(Payment::getAmount).sum();
        int registrations = (int) DataStore.bookings.stream()
                .filter(booking -> "Booked".equalsIgnoreCase(booking.getStatus())
                        && YearMonth.from(booking.getSessionDate()).equals(month)).count();
        return new PeriodSummary(label, chartLabel, revenue, registrations);
    }

    private PeriodSummary summary(int yearValue, String label, String chartLabel) {
        double revenue = 0;
        int registrations = 0;
        for (int month = 1; month <= 12; month++) {
            PeriodSummary monthly = summary(YearMonth.of(yearValue, month), "", "");
            revenue += monthly.revenue;
            registrations += monthly.registrations;
        }
        return new PeriodSummary(label, chartLabel, revenue, registrations);
    }

    private static final class PeriodSummary {
        private final String label;
        private final String chartLabel;
        private final double revenue;
        private final int registrations;

        private PeriodSummary(String label, String chartLabel, double revenue, int registrations) {
            this.label = label;
            this.chartLabel = chartLabel;
            this.revenue = revenue;
            this.registrations = registrations;
        }
    }

    private static final class RevenueChart extends JPanel {
        private List<String> labels = new ArrayList<>();
        private List<Double> values = new ArrayList<>();

        private RevenueChart() {
            setBackground(Theme.WHITE);
        }

        private void setData(List<String> labels, List<Double> values) {
            this.labels = new ArrayList<>(labels);
            this.values = new ArrayList<>(values);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int left = 64, right = 22, top = 24, bottom = 42;
            int width = Math.max(1, getWidth() - left - right);
            int height = Math.max(1, getHeight() - top - bottom);
            if (values.isEmpty()) {
                g.setColor(Theme.GRAY);
                g.setFont(Theme.font(13));
                g.drawString("No matching revenue periods.", left, top + 24);
                g.dispose();
                return;
            }

            double max = 0;
            for (Double value : values) max = Math.max(max, value);
            if (max == 0) max = 1;
            g.setFont(Theme.font(10));
            FontMetrics metrics = g.getFontMetrics();
            for (int step = 0; step <= 4; step++) {
                int y = top + height - height * step / 4;
                double amount = max * step / 4;
                g.setColor(Theme.LIGHT_BLUE);
                g.drawLine(left, y, left + width, y);
                g.setColor(Theme.GRAY);
                String tick = String.format(Locale.ENGLISH, "%.0f", amount);
                g.drawString(tick, left - metrics.stringWidth(tick) - 8, y + 4);
            }

            int count = values.size();
            int previousX = 0, previousY = 0;
            g.setColor(Theme.MAIN_BLUE);
            g.setStroke(new BasicStroke(2.5f));
            for (int i = 0; i < count; i++) {
                int x = left + (count == 1 ? width / 2 : width * i / (count - 1));
                int y = top + height - (int) Math.round(height * values.get(i) / max);
                if (i > 0) g.drawLine(previousX, previousY, x, y);
                g.fillOval(x - 4, y - 4, 8, 8);
                previousX = x;
                previousY = y;
                String label = labels.get(i);
                int labelWidth = metrics.stringWidth(label);
                int labelX = Math.max(left, Math.min(x - labelWidth / 2, left + width - labelWidth));
                g.setColor(Theme.GRAY);
                g.drawString(label, labelX, top + height + 22);
                g.setColor(Theme.MAIN_BLUE);
            }
            g.dispose();
        }
    }
}
