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
 *  - Bookings are NON-REFUNDABLE when the student cancels (payment becomes "No Refund").
 *    Instead, before the class starts the student can change the booking to another
 *    session or another class of the same or lower price.
 *  - If the ACADEMY / INSTRUCTOR cancels a session, the student is refunded: the payment
 *    becomes "Refunded" and a negative "Refund" record keeps revenue totals correct.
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
        // final safety check with fresh seat counts: a full or started session can never be booked,
        // whichever screen the booking comes from
        for (Session s : sessions) {
            Session fresh = DataStore.session(s.getClassInfo(), s.getDate());
            if (fresh.getSeatsLeft() <= 0) {
                throw new IllegalStateException(s.getClassInfo().getName() + " on " + academy.data.Format.date(s.getDate())
                        + " is full. Nothing was charged.");
            }
            if (hasStarted(fresh)) {
                throw new IllegalStateException(s.getClassInfo().getName() + " on " + academy.data.Format.date(s.getDate())
                        + " has already started. Nothing was charged.");
            }
        }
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

    /** Seats shown to students, e.g. "3 left of 8" or "Full" (never "8 / 8", which looks like fully booked). */
    public static String seatsText(Session s) {
        return s.getSeatsLeft() <= 0 ? "Full" : s.getSeatsLeft() + " left of " + s.getClassInfo().getCapacity();
    }

    /* ---------- student cancels: no refund ---------- */

    /** Student cancels their own booking. The seat is released but the payment is not refunded. */
    public static void cancelByStudent(Booking b) {
        b.setStatus("Cancelled");
        Payment p = paymentOf(b);
        if (p != null && Payment.PAID.equals(p.getStatus())) p.setStatus(Payment.NO_REFUND);
        DataStore.saveBookings();
        DataStore.savePayments();
    }

    /* ---------- student changes booking to another session / class ---------- */

    /** Amount the student paid for this booking (0 if unknown). */
    public static double paidFor(Booking b) {
        Payment p = paymentOf(b);
        return p == null ? priceOf(b) : p.getAmount();
    }

    /** @return why the booking can't be moved to this session, or null if it can */
    public static String changeProblem(Booking b, Session target) {
        ClassInfo c = target.getClassInfo();
        if (c.getId().equals(b.getClassId()) && target.getDate().equals(b.getSessionDate())) return "This is your current booking.";
        if (hasStarted(target)) return "This session has already started.";
        if (cancelledByInstructor(c.getId(), target.getDate())) return "This session was cancelled by the instructor.";
        if (target.getSeatsLeft() <= 0) return "This session is full.";
        if (alreadyBooked(b.getStudentId(), c.getId(), target.getDate())) return "You already booked this session.";
        if (c.getSessionFee() > paidFor(b) + 0.001)
            return c.getName() + " costs " + academy.data.Format.rm(c.getSessionFee()) + ", more than the "
                    + academy.data.Format.rm(paidFor(b)) + " you paid. Please book it separately.";
        return null;
    }

    /** Moves a paid booking to another session (same or another class). No money changes hands. */
    public static void changeBooking(Booking b, Session target) {
        String problem = changeProblem(b, target);
        if (problem != null) throw new IllegalArgumentException(problem);
        ClassInfo c = target.getClassInfo();
        b.setClassId(c.getId());
        b.setSessionDate(target.getDate());
        c.enrol(b.getStudentId());                       // so the Attendance Officer can mark them
        Payment p = paymentOf(b);
        if (p != null) { p.setClassId(c.getId()); p.setMonth(YearMonth.from(target.getDate())); }
        DataStore.saveClasses();
        DataStore.saveBookings();
        DataStore.savePayments();
    }

    /**
     * Academy / instructor cancels a booking: the payment is refunded.
     * (Used when an instructor cancels a session or removes a class day.)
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
