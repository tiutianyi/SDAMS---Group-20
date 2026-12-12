package academy.data;

import static academy.data.DataStore.*;

import java.time.*;
import java.util.Arrays;
import java.util.List;

import academy.model.*;

/**
 * Sample data used the first time the program runs (when the data folder is empty).
 * Dates are worked out from today, so the sample always has recent and upcoming classes.
 */
final class Seed {

    private Seed() { }

    static void create() {
        LocalDate today = LocalDate.now();

        /* ---------- students ---------- */
        students.add(new Student("S001", "CELINE TAN SI NING", "", ""));
        students.add(new Student("S002", "LENG JUNG XUNG", "", ""));
        students.add(new Student("S003", "TAN YEN XIN", "", ""));
        students.add(new Student("S004", "THEN WEN BIN", "", ""));
        students.add(new Student("S005", "TIU TIAN YI", "", ""));
        students.add(new Student("S006", "VICTOR THAM", "", ""));

        /* ---------- instructors ---------- */
        instructors.add(new Instructor("I001", "Sensei Lim Wei", "Karate"));
        instructors.add(new Instructor("I002", "Coach Farid", "Muay Thai, Krav Maga"));
        instructors.add(new Instructor("I003", "Master Kang", "Taekwondo"));
        staff.add(new StaffMember("F001", "F", "Facilities Officer", "", "", "Facilities Officer"));
        staff.add(new StaffMember("O001", "O", "Attendance Officer", "", "", "Attendance Officer"));

        /* ---------- classes (with enrolled students) ---------- */
        classes.add(new ClassInfo("C001", "Karate Beginner", "Karate", "I001",
                days(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), LocalTime.of(18, 0), 90, 12, 30, "Dojo A",
                Arrays.asList("S001", "S002", "S003", "S004")));
        classes.add(new ClassInfo("C002", "Muay Thai Fundamentals", "Muay Thai", "I002",
                days(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY), LocalTime.of(19, 0), 90, 10, 35, "Ring Room",
                Arrays.asList("S003", "S004", "S005", "S006")));
        classes.add(new ClassInfo("C003", "Taekwondo Intermediate", "Taekwondo", "I003",
                days(DayOfWeek.SATURDAY), LocalTime.of(10, 0), 120, 15, 40, "Dojo B",
                Arrays.asList("S001", "S002", "S005", "S006")));
        classes.add(new ClassInfo("C004", "Krav Maga Self Defence", "Krav Maga", "I002",
                days(DayOfWeek.SUNDAY), LocalTime.of(9, 0), 90, 8, 25, "Studio 1",
                Arrays.asList("S001", "S003", "S005")));

        /* ---------- attendance for the last 4 months (so monthly statistics have history) ---------- */
        String[] pattern = { "Present", "Present", "Present", "Late", "Present", "Absent", "Present" };
        int n = 1, k = 0;
        for (Session s : sessionsBetween(today.minusDays(120), today.minusDays(1))) {
            for (String sid : s.getClassInfo().getStudentIds()) {
                attendance.add(new AttendanceRecord(String.format("A%04d", n++), s.getClassInfo().getId(), sid,
                        s.getDate(), pattern[k++ % pattern.length], ""));
            }
        }

        /* ---------- bookings: past (completed), upcoming and cancelled ---------- */
        int b = 1;
        for (Session s : sessionsBetween(today.minusDays(10), today.plusDays(10))) {
            for (String sid : s.getClassInfo().getStudentIds()) {
                if ((sid.hashCode() + s.getDate().getDayOfMonth()) % 3 == 0) continue; // not everyone books
                bookings.add(new Booking(String.format("B%04d", b++), sid, s.getClassInfo().getId(), s.getDate(),
                        "Booked", earlier(s.getDate().minusDays(5), today)));   // booked (and paid) before the class, never in the future
            }
        }
        /* ---------- payments: students pay before booking, so every booking has a payment ---------- */
        int p = 1;
        for (Booking bk : bookings) {
            ClassInfo c = DataStore.classInfo(bk.getClassId());
            String id = String.format("P%04d", p++);
            YearMonth m = YearMonth.from(bk.getSessionDate());
            payments.add(new Payment(id, bk.getStudentId(), c.getId(), m, c.getSessionFee(),
                    Payment.METHODS[p % Payment.METHODS.length], bk.getBookedOn(), paymentReference(m, id),
                    bk.getId(), Payment.PAID));
        }

        /* one paid upcoming booking of the first student was cancelled and refunded */
        for (Payment pay : payments) {
            Booking bk = bookings.stream().filter(x -> x.getId().equals(pay.getBookingId())).findFirst().orElse(null);
            if (bk != null && bk.getStudentId().equals("S001") && bk.getSessionDate().isAfter(today)) {
                bk.setStatus("Cancelled");
                pay.setStatus(Payment.REFUNDED);
                String rid = String.format("P%04d", p++);
                payments.add(new Payment(rid, pay.getStudentId(), pay.getClassId(), pay.getMonth(), -pay.getAmount(),
                        Payment.REFUND, today.minusDays(1), paymentReference(pay.getMonth(), rid), bk.getId(), Payment.REFUND));
                break;
            }
        }

        /* ---------- ratings ---------- */
        ratings.add(new Rating("R0001", "S001", "I001", "C001", 5, "Very patient and explains techniques clearly.", today.minusDays(6)));
        ratings.add(new Rating("R0002", "S003", "I002", "C004", 4, "Practical and confidence building.", today.minusDays(9)));
        ratings.add(new Rating("R0003", "S002", "I001", "C001", 4, "Good pace for beginners.", today.minusDays(7)));
        ratings.add(new Rating("R0004", "S006", "I003", "C003", 5, "Great kicking drills!", today.minusDays(10)));
    }

    static void createAdministrators() {
        administrators.add(new Administrator("ADM001", "Jordan Lee", "jordan.lee"));
        administrators.add(new Administrator("ADM002", "Taylor Chen", "taylor.chen"));
        administrators.add(new Administrator("ADM003", "Casey Wong", "casey.wong"));
        administrators.add(new Administrator("ADM004", "Morgan Tan", "morgan.tan"));
    }

    static void createRevenue() {
        addRevenue(2024, new int[] { 20, 22, 24, 23, 26, 28, 27, 30, 29, 32, 34, 38 },
                new double[] { 3000, 3300, 3600, 3450, 3900, 4200, 4050, 4500, 4350, 4800, 5100, 5700 });
        addRevenue(2025, new int[] { 28, 31, 34, 33, 37, 39, 38, 42, 41, 46, 49, 54 },
                new double[] { 4200, 4650, 5100, 4950, 5550, 5850, 5700, 6300, 6150, 6900, 7350, 8100 });
        addRevenue(2026, new int[] { 32, 36, 41, 39, 45, 50, 48, 55, 53, 61, 65, 72 },
                new double[] { 4800, 5400, 6120, 5880, 6840, 7560, 7200, 8280, 8040, 9360, 9900, 10800 });
    }

    private static void addRevenue(int year, int[] registrations, double[] revenue) {
        for (int month = 1; month <= 12; month++) {
            monthlyRevenue.add(new DataStore.RevenueRecord(YearMonth.of(year, month),
                    registrations[month - 1], revenue[month - 1]));
        }
    }

    private static LocalDate earlier(LocalDate a, LocalDate b) { return a.isBefore(b) ? a : b; }

    private static List<DayOfWeek> days(DayOfWeek... d) { return Arrays.asList(d); }
}
