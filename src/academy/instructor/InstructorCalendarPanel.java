
package academy.instructor;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.Year;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import academy.common.Theme;
import academy.data.DataStore;
import academy.model.ClassInfo;
import academy.model.Session;

public class InstructorCalendarPanel extends JPanel {

    private final String instructorId;
    private final Consumer<LocalDate> dateSelected;

    private YearMonth displayedMonth;
    private LocalDate selectedDate;

    private final JPanel calendarGrid = new JPanel(
            new GridLayout(0, 7, 5, 5)
    );

    private final JLabel monthTitle = new JLabel(
            "", SwingConstants.CENTER
    );

    private final JComboBox<String> monthBox = new JComboBox<>();

    private final JComboBox<Integer> yearBox = new JComboBox<>();

    private boolean updatingControls = false;

    public InstructorCalendarPanel(
            String instructorId,
            Consumer<LocalDate> dateSelected
    ) {

        this.instructorId = instructorId;
        this.dateSelected = dateSelected;

        displayedMonth = YearMonth.now();
        selectedDate = LocalDate.now();

        setLayout(new BorderLayout(0, 15));
        setBackground(Theme.WHITE);
        setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));

        buildHeader();
        buildCalendar();

        updateMonthControls();   // FIX: show the current month/year in the dropdowns when the calendar opens
        refreshCalendar();
    }

    // ================= HEADER =================

    private void buildHeader() {

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JButton todayButton = new TodayButton();
        styleButton(todayButton, true);

        todayButton.addActionListener(e -> {

            displayedMonth = YearMonth.now();
            selectedDate = LocalDate.now();

            updateMonthControls();
            refreshCalendar();

            dateSelected.accept(selectedDate);
        });

        JButton previousButton = new JButton("\u2039");
        JButton nextButton = new JButton("\u203A");

        styleArrow(previousButton);
        styleArrow(nextButton);

        previousButton.addActionListener(e -> changeMonth(-1));
        nextButton.addActionListener(e -> changeMonth(1));

        monthTitle.setFont(Theme.bold(19));
        monthTitle.setForeground(Theme.DARKER_BLUE);

        JPanel navigation = new JPanel(
                new FlowLayout(FlowLayout.CENTER, 12, 0)
        );

        navigation.setOpaque(false);

        navigation.add(previousButton);
        navigation.add(monthTitle);
        navigation.add(nextButton);

        JPanel rightControls = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 6, 0)
        );

        rightControls.setOpaque(false);

        for (int i = 1; i <= 12; i++) {

            monthBox.addItem(
                    java.time.Month.of(i).getDisplayName(
                            TextStyle.FULL,
                            Locale.ENGLISH
                    )
            );
        }

        int currentYear = Year.now().getValue();

        for (int year = currentYear - 5;
             year <= currentYear + 5;
             year++) {

            yearBox.addItem(year);
        }

        monthBox.setFont(Theme.font(12));
        yearBox.setFont(Theme.font(12));

        monthBox.setPreferredSize(new Dimension(115, 32));
        yearBox.setPreferredSize(new Dimension(80, 32));

        monthBox.addActionListener(e -> applyMonthSelection());
        yearBox.addActionListener(e -> applyMonthSelection());

        rightControls.add(monthBox);
        rightControls.add(yearBox);

        header.add(todayButton, BorderLayout.WEST);
        header.add(navigation, BorderLayout.CENTER);
        header.add(rightControls, BorderLayout.EAST);

        add(header, BorderLayout.NORTH);
    }

    private void buildCalendar() {

        JPanel calendar = new JPanel(new BorderLayout(0, 8));
        calendar.setBackground(Theme.WHITE);

        JPanel weekdays = new JPanel(new GridLayout(1, 7));
        weekdays.setBackground(Theme.WHITE);

        String[] names = {
                "Sun", "Mon", "Tue", "Wed",
                "Thu", "Fri", "Sat"
        };

        for (String name : names) {

            JLabel label = new JLabel(
                    name,
                    SwingConstants.CENTER
            );

            label.setFont(Theme.bold(12));
            label.setForeground(Theme.GRAY);

            weekdays.add(label);
        }

        calendarGrid.setBackground(Theme.WHITE);

        calendar.add(weekdays, BorderLayout.NORTH);
        calendar.add(calendarGrid, BorderLayout.CENTER);

        add(calendar, BorderLayout.CENTER);
    }

    // ================= MONTH NAVIGATION =================

    private void changeMonth(int amount) {

        displayedMonth = displayedMonth.plusMonths(amount);

        selectedDate = displayedMonth.atDay(1);

        updateMonthControls();
        refreshCalendar();
    }

    private void applyMonthSelection() {

        if (updatingControls) {
            return;
        }

        Integer year = (Integer) yearBox.getSelectedItem();
        int monthIndex = monthBox.getSelectedIndex();

        if (year == null || monthIndex < 0) {
            return;
        }

        displayedMonth = YearMonth.of(
                year,
                monthIndex + 1
        );

        selectedDate = displayedMonth.atDay(1);

        refreshCalendar();
    }

    private void updateMonthControls() {

        updatingControls = true;

        monthBox.setSelectedIndex(
                displayedMonth.getMonthValue() - 1
        );

        yearBox.setSelectedItem(
                displayedMonth.getYear()
        );

        updatingControls = false;
    }

    // ================= CALENDAR CONTENT =================

    public void refreshCalendar() {

        calendarGrid.removeAll();

        monthTitle.setText(
                displayedMonth.getMonth().getDisplayName(
                        TextStyle.FULL,
                        Locale.ENGLISH
                ).toUpperCase()
                + " "
                + displayedMonth.getYear()
        );

        Map<LocalDate, List<ClassInfo>> classesByDate =
                getClassesByDate();

        LocalDate firstDay = displayedMonth.atDay(1);

        int firstDayOffset =
                firstDay.getDayOfWeek().getValue() % 7;

        int daysInMonth = displayedMonth.lengthOfMonth();

        int totalCells = 42;

        for (int i = 0; i < totalCells; i++) {

            int dayNumber = i - firstDayOffset + 1;

            if (dayNumber < 1 || dayNumber > daysInMonth) {

                JPanel emptyCell = new JPanel();
                emptyCell.setBackground(Theme.WHITE);

                calendarGrid.add(emptyCell);

                continue;
            }

            LocalDate date = displayedMonth.atDay(dayNumber);

            List<ClassInfo> dayClasses =
                    classesByDate.getOrDefault(
                            date,
                            new ArrayList<>()
                    );

            calendarGrid.add(
                    createDayCell(date, dayClasses)
            );
        }

        calendarGrid.revalidate();
        calendarGrid.repaint();
    }

    private Map<LocalDate, List<ClassInfo>> getClassesByDate() {

        Map<LocalDate, List<ClassInfo>> result =
                new HashMap<>();

        List<Session> sessions = DataStore.sessionsBetween(
                displayedMonth.atDay(1),
                displayedMonth.atEndOfMonth()
        );

        for (Session session : sessions) {

            ClassInfo c = session.getClassInfo();

            if (!c.getInstructorId().equals(instructorId)) {
                continue;
            }

            result.computeIfAbsent(
                    session.getDate(),
                    key -> new ArrayList<>()
            ).add(c);
        }

        return result;
    }

    private JPanel createDayCell(
            LocalDate date,
            List<ClassInfo> dayClasses
    ) {

        JPanel cell = new JPanel(new BorderLayout(0, 4));

        boolean hasClasses = !dayClasses.isEmpty();

        boolean isToday = date.equals(LocalDate.now());

        boolean isSelected = date.equals(selectedDate);

        Color background = isSelected
                ? Theme.LIGHT_BLUE
                : Theme.WHITE;

        cell.setBackground(background);

        cell.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(
                                Theme.LIGHT_BLUE
                        ),
                        BorderFactory.createEmptyBorder(
                                6, 4, 4, 4
                        )
                )
        );

        JButton dayButton = new JButton(
                String.valueOf(date.getDayOfMonth())
        );

        dayButton.setHorizontalAlignment(SwingConstants.LEFT);
        dayButton.setFont(
                isToday ? Theme.bold(13) : Theme.font(12)
        );

        dayButton.setForeground(
                isToday ? Theme.ABSENT : Theme.DARKER_BLUE
        );

        dayButton.setBackground(background);
        dayButton.setBorderPainted(false);
        dayButton.setContentAreaFilled(false);
        dayButton.setFocusPainted(false);
        dayButton.setCursor(
                Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        );

        dayButton.addActionListener(e -> {

            selectedDate = date;

            refreshCalendar();

            dateSelected.accept(date);
        });

        cell.add(dayButton, BorderLayout.NORTH);

        if (hasClasses) {

            JLabel dot = new JLabel(
                    "\u25CF",
                    SwingConstants.CENTER
            );

            dot.setFont(Theme.symbol(14));   // FIX: Poppins has no dot symbol, Dialog font always does
            dot.setForeground(Theme.ABSENT);

            String tooltip = dayClasses.stream()
                    .map(ClassInfo::getName)
                    .distinct()
                    .reduce((a, b) -> a + ", " + b)
                    .orElse("");

            dot.setToolTipText(tooltip);

            cell.add(dot, BorderLayout.CENTER);

            JLabel count = new JLabel(
                    dayClasses.size() == 1
                            ? "1 class"
                            : dayClasses.size() + " classes",
                    SwingConstants.CENTER
            );

            count.setFont(Theme.font(9));
            count.setForeground(Theme.GRAY);

            cell.add(count, BorderLayout.SOUTH);
        }

        return cell;
    }

    // ================= STYLING =================

    private void styleButton(
            JButton button,
            boolean primary
    ) {

        button.setFont(Theme.bold(12));
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setOpaque(false);
        button.setCursor(
                Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        );

        if (primary) {
            button.setBackground(Theme.MAIN_BLUE);
            button.setForeground(Theme.WHITE);
        }
    }

    /**
     * Custom-painted Today button.
     * Its blue background and white text stay the same whether enabled or disabled.
     */
    private static class TodayButton extends JButton {

        TodayButton() {
            super("Today");
            setPreferredSize(new Dimension(82, 40));
            setMinimumSize(new Dimension(82, 40));
            setMaximumSize(new Dimension(82, 40));
        }

        @Override
        protected void paintComponent(java.awt.Graphics g) {
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();

            g2.setRenderingHint(
                    java.awt.RenderingHints.KEY_ANTIALIASING,
                    java.awt.RenderingHints.VALUE_ANTIALIAS_ON
            );

            // Keep the same blue-and-white appearance in every button state.
            g2.setColor(Theme.MAIN_BLUE);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);

            g2.setFont(getFont());
            g2.setColor(Theme.WHITE);

            java.awt.FontMetrics metrics = g2.getFontMetrics();
            String text = getText();

            int textX = (getWidth() - metrics.stringWidth(text)) / 2;
            int textY = (getHeight() - metrics.getHeight()) / 2
                    + metrics.getAscent();

            g2.drawString(text, textX, textY);
            g2.dispose();
        }
    }

    private void styleArrow(JButton button) {

        button.setFont(Theme.bold(24));
        button.setForeground(Theme.DARKER_BLUE);
        button.setBackground(Theme.WHITE);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setCursor(
                Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        );
    }

    public YearMonth getDisplayedMonth() {
        return displayedMonth;
    }

    public LocalDate getSelectedDate() {
        return selectedDate;
    }
}
