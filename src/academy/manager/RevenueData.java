package academy.manager;

import java.time.YearMonth;

import academy.data.DataStore;
import academy.model.Booking;
import academy.model.Payment;

/**
 * Revenue and registration figures for the Manager's Overview and Revenue Report.
 *
 * For any month that has real bookings or payments in the system, the real records are used:
 *   revenue       = sum of payments for sessions in that month (refunds are negative, so they are subtracted)
 *   registrations = bookings for that month that were not cancelled
 * Older months without real records use the stored history (revenue.txt).
 */
final class RevenueData {

    private RevenueData() { }

    /** True if the system has real payments or bookings for this month. */
    static boolean hasRealData(YearMonth month) {
        for (Payment p : DataStore.payments) if (p.getMonth().equals(month)) return true;
        for (Booking b : DataStore.bookings) if (YearMonth.from(b.getSessionDate()).equals(month)) return true;
        return false;
    }

    static double revenue(YearMonth month) {
        if (hasRealData(month)) {
            return DataStore.payments.stream().filter(p -> p.getMonth().equals(month))
                    .mapToDouble(Payment::getAmount).sum();
        }
        DataStore.RevenueRecord r = history(month);
        return r == null ? 0 : r.getRevenue();
    }

    static int registrations(YearMonth month) {
        if (hasRealData(month)) {
            return (int) DataStore.bookings.stream()
                    .filter(b -> !"Cancelled".equalsIgnoreCase(b.getStatus())
                            && YearMonth.from(b.getSessionDate()).equals(month))
                    .count();
        }
        DataStore.RevenueRecord r = history(month);
        return r == null ? 0 : r.getRegistrations();
    }

    /** All revenue ever: history months + every month with real payments. */
    static double totalRevenue() {
        double total = 0;
        for (DataStore.RevenueRecord r : DataStore.monthlyRevenue) if (!hasRealData(r.getMonth())) total += r.getRevenue();
        for (Payment p : DataStore.payments) total += p.getAmount();
        return total;
    }

    /** All registrations ever: history months + every real booking that was not cancelled. */
    static int totalRegistrations() {
        int total = 0;
        for (DataStore.RevenueRecord r : DataStore.monthlyRevenue) if (!hasRealData(r.getMonth())) total += r.getRegistrations();
        for (Booking b : DataStore.bookings) if (!"Cancelled".equalsIgnoreCase(b.getStatus())) total++;
        return total;
    }

    private static DataStore.RevenueRecord history(YearMonth month) {
        for (DataStore.RevenueRecord r : DataStore.monthlyRevenue) if (r.getMonth().equals(month)) return r;
        return null;
    }
}
