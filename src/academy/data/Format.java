package academy.data;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Display formats used on every page. */
public final class Format {
    private Format() { }

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);

    public static String date(LocalDate d) { return d == null ? "-" : d.format(DATE); }
    public static String time(LocalTime t) { return t == null ? "-" : t.format(TIME).toUpperCase(); }
    public static String month(YearMonth m) { return m == null ? "-" : m.format(MONTH); }
    public static String rm(double amount) {
        if (Math.abs(amount) < 0.005) amount = 0;   // avoid "RM -0.00"
        return amount < 0 ? String.format("- RM %.2f", -amount) : String.format("RM %.2f", amount);
    }

    /** e.g. 4 -> four filled stars and one empty star */
    public static String stars(int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= 5; i++) sb.append(i <= n ? '\u2605' : '\u2606');
        return sb.toString();
    }

    public static String orDash(String s) { return s == null || s.trim().isEmpty() ? "-" : s; }
}
