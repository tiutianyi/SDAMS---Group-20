package academy.student;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import academy.data.DataStore;
import academy.model.Booking;
import academy.model.ClassInfo;
import academy.model.Payment;
import academy.model.Session;

/**
 * Pay-per-session rules for students.
 *
 *  - Every class session costs the class's session fee.
 *  - A student must PAY to book: paying creates the booking and the payment together.
 *  - The student uploads a picture of the payment receipt as proof of payment.
 *  - One payment can cover several sessions (they share one reference number).
 *  - Cancelling a paid booking refunds it: the payment becomes "Refunded" and a
 *    negative "Refund" record is added so revenue totals stay correct.
 */
public final class Billing {

    private Billing() { }

    public static double priceOf(Booking b) {
        ClassInfo c = DataStore.classInfo(b.getClassId());
        return c == null ? 0 : c.getSessionFee();
    }

    /** The payment made for a booking (Paid or Refunded), or null if there is none. */
    public static Payment paymentOf(Booking b) {
        return DataStore.payments.stream()
                .filter(p -> b.getId().equals(p.getBookingId()) && !p.isRefundRecord())
                .findFirst().orElse(null);
    }

    /** "Paid", "Refunded", or "-" when there is no payment (e.g. old data). */
    public static String paymentStatus(Booking b) {
        Payment p = paymentOf(b);
        return p == null ? "-" : p.getStatus();
    }

    /** A session can only be booked (or rescheduled to) before it starts. */
    public static boolean hasStarted(Session s) {
        return !java.time.LocalDateTime.of(s.getDate(), s.getClassInfo().getTime()).isAfter(java.time.LocalDateTime.now());
    }

    /* ---------- link with the Instructor module ---------- */

    /** True if the instructor cancelled this class session (Instructor > Manage Class Schedule). */
    public static boolean cancelledByInstructor(String classId, LocalDate date) {
        return academy.instructor.CancelledSessionStore.isCancelled(classId, date);
    }

    public static String instructorCancelReason(String classId, LocalDate date) {
        String r = academy.instructor.CancelledSessionStore.getReason(classId, date);
        return r == null || r.isEmpty() ? "-" : r;
    }

    /**
     * Any booking whose session was cancelled by the instructor is cancelled and refunded.
     * Runs for all students, so refunds are recorded even if a student hasn't logged in.
     * @return the bookings of the given student that were refunded now
     */
    public static List<Booking> processInstructorCancellations(String studentId) {
        List<Booking> mine = new java.util.ArrayList<>();
        for (Booking b : new java.util.ArrayList<>(DataStore.bookings)) {
            if ("Booked".equals(b.getStatus()) && cancelledByInstructor(b.getClassId(), b.getSessionDate())) {
                cancel(b);
                if (b.getStudentId().equals(studentId)) mine.add(b);
            }
        }
        return mine;
    }

    /** True if the student already has an active booking for this class on this date. */
    public static boolean alreadyBooked(String studentId, String classId, LocalDate date) {
        return DataStore.bookings.stream().anyMatch(b -> b.getStudentId().equals(studentId)
                && b.getClassId().equals(classId) && b.getSessionDate().equals(date) && "Booked".equals(b.getStatus()));
    }

    /**
     * Pays for the chosen sessions and books them, in one transaction.
     * @param receipt picture of the payment receipt (proof of payment)
     * @return the reference number shared by all the new payments
     */
    public static String payAndBook(String studentId, List<Session> sessions, String method, java.io.File receipt)
            throws java.io.IOException {
        String reference = null;
        List<Payment> created = new java.util.ArrayList<>();
        for (Session s : sessions) {
            ClassInfo c = s.getClassInfo();
            if (alreadyBooked(studentId, c.getId(), s.getDate())) continue;

            if (cancelledByInstructor(c.getId(), s.getDate())) continue;   // instructor cancelled this session

            String bookingId = DataStore.nextBookingId();
            DataStore.bookings.add(new Booking(bookingId, studentId, c.getId(), s.getDate(), "Booked", LocalDate.now()));

            String payId = DataStore.nextPaymentId();
            if (reference == null) reference = DataStore.paymentReference(YearMonth.now(), payId);
            Payment pay = new Payment(payId, studentId, c.getId(), YearMonth.from(s.getDate()), c.getSessionFee(),
                    method, LocalDate.now(), reference, bookingId, Payment.PAID);
            DataStore.payments.add(pay);
            created.add(pay);
        }
        if (reference != null && receipt != null) {
            String saved = ReceiptImages.save(receipt, reference);   // copy picture into data/receipts
            for (Payment pay : created) pay.setReceiptFile(saved);
        }
        // booking a class enrols the student, so the Attendance Officer can mark their attendance
        for (Session s : sessions) s.getClassInfo().enrol(studentId);
        DataStore.saveClasses();
        DataStore.saveBookings();
        DataStore.savePayments();
        return reference;
    }

    /**
     * Cancels a booking. If it was paid, the payment is refunded.
     * @return the refunded amount (0 if there was nothing to refund)
     */
    public static double cancel(Booking b) {
        b.setStatus("Cancelled");
        DataStore.saveBookings();
        Payment p = paymentOf(b);
        if (p == null || !Payment.PAID.equals(p.getStatus())) return 0;

        p.setStatus(Payment.REFUNDED);
        String id = DataStore.nextPaymentId();
        DataStore.payments.add(new Payment(id, p.getStudentId(), p.getClassId(), p.getMonth(), -p.getAmount(),
                Payment.REFUND, LocalDate.now(), DataStore.paymentReference(YearMonth.now(), id),
                b.getId(), Payment.REFUND));
        DataStore.savePayments();
        return p.getAmount();
    }

    /** Session date of the booking a payment belongs to (null for old payments without a booking). */
    public static LocalDate sessionDateOf(Payment p) {
        return DataStore.bookings.stream().filter(b -> b.getId().equals(p.getBookingId()))
                .map(Booking::getSessionDate).findFirst().orElse(null);
    }
}
